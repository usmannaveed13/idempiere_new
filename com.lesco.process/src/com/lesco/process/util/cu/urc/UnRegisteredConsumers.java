package com.lesco.process.util.cu.urc;

import java.util.ArrayList;

import org.adempiere.exceptions.AdempiereException;
import org.compiere.process.ProcessInfo;
import org.compiere.util.CLogger;

import com.lesco.process.process.cm.ErrorDescription;
import com.lesco.process.process.cm.pbl_cls_Document;
import com.lesco.process.util.BillInstalmentWindow;
import com.lesco.process.util.cu.pbl_cls_NewApplicationDocument;
import com.lesco.process.util.cu.nca.ActivationValidateHelpers.cls_BatchNumber;
import com.lesco.process.util.cu.nca.ActivationValidateHelpers.cls_NICNumber;
import com.lesco.process.util.cu.nca.ActivationValidateHelpers.cls_OperationUnit;
import com.lesco.process.util.cu.nca.ActivationValidateHelpers.cls_ReferenceNo_Parser;
import com.lesco.process.util.cu.nca.ActivationValidateHelpers.cls_ReferenceNumber;

/**
 * Port of the "Un Registered Consumers" part of Compiere <code>org.compiere.lesco.CUStateManager</code> (deployed C:\Compiere2\lib\Compiere.jar,
 * decompiled; same logic as E:\lesco): button Submit (process 1001560 "Submit_UnRegisteredConsumers") of window 1000808 "Un Registered
 * Consumers" (menu 1000941, one tab CU_CP136D).
 * <ul>
 * <li>doIt branch 1001560: result set CU_CP136D of the record, submit, window closed, "Submit Successfully "</li>
 * <li>pbl_bln_submitUnRegisteredConsumers: validation, then pbl_cls_NewApplicationDocument.pbl_bln_InsertUnRegisteredConsumers (document
 * type 125, status 18 Submitted) and pbl_bln_DeleteFromUnRegisteredConsumers (window row) in one transaction</li>
 * <li>pbl_bln_ValidateUnRegisteredConsumers: feeder of the sub-division (2326), neighbour reference no (parse / batch / customer in master
 * data, 2026), neighbour = new reference no (2172), new reference no (parse, not a customer in form data TBL_CUSTOMER of another
 * document or in master data 2040, batch / OU, active in master / form data), consumer no must have 7 digits (2039) and start with 888
 * (2548), tariff (2020 / 2037), name (2019), period (2549), units (2550), amount (2551), relation name (2123), address (2035), amount =
 * FNC_GET_SEGREGATED_BILL of the units for any active customer of the tariff in that batch / OU (3637), NIC (cls_NICNumber)</li>
 * </ul>
 * The checker classes are the ones of the New Connection port (util.cu.nca.ActivationValidateHelpers).
 * <p>
 * Kept as in Compiere: the neighbour OU check 2146 never fires (it compares with the new OU before that is parsed); any exception in the
 * validation (for example no active customer of the tariff in that batch / OU, so the bill function gets no customer) gives 2556.
 * <p>
 * Differences: errors are raised as AdempiereException; when the validation passed but a statement failed, Compiere returned the text
 * "Valid User Information" as if nothing happened - here "Submit failed, nothing was saved" is shown; the window is closed with
 * BillInstalmentWindow.closeAfterSubmit (Compiere pi.setCloseWindow()).
 */
public class UnRegisteredConsumers {

	private static final CLogger log = CLogger.getCLogger(UnRegisteredConsumers.class);

	public static final int PROCESS_SUBMIT = 1001560;
	/** window "Un Registered Consumers" (also opened by the Customer Updates Queue Edit / View Details and the Finalized View Details) */
	public static final int WINDOW = 1000808;
	public static final String T_CP136D = pbl_cls_NewApplicationDocument.T_CP136D, KEY = "CU_CP136D_ID";
	/** Compiere DB.getNextID(ctx, "CU_CP136D") = Oracle sequence CU_CP136D_SEQ */
	public static final String SEQ_CP136D = "CU_CP136D_SEQ";
	/** TBL_DOC_TYPES "Un-Registered Consumers" */
	public static final int DOCT_UNREG = 125;

	private String m_pvt_str_Errors = "";
	private boolean flag = true;

	/** button 1001560 Submit: Record_ID = CU_CP136D_ID. Returns the message and closes the window; AdempiereException on error. */
	public static String submit(ProcessInfo pi, int recordId, int userId) {
		log.info("Submit Un Registered Consumers CU_CP136D_ID=" + recordId + " user=" + userId);
		UnRegisteredConsumers b = new UnRegisteredConsumers();
		pbl_cls_NewApplicationDocument obj_UserDoc = new pbl_cls_NewApplicationDocument(userId);
		try {
			obj_UserDoc.pbl_bln_addNewTable(T_CP136D, "Select * from CU_CP136D where CU_CP136D_ID=" + recordId);
			if (b.pbl_bln_submitUnRegisteredConsumers(obj_UserDoc, recordId)) {
				String msg = "Submit Successfully ";
				BillInstalmentWindow.closeAfterSubmit(pi, msg);
				return msg;
			}
			String text;
			if (!b.flag || !"Valid User Information".equals(b.m_pvt_str_Errors))
				text = b.m_pvt_str_Errors.trim();
			else
				text = "Submit failed, nothing was saved. Details are in the server log.";
			throw new AdempiereException(text.isEmpty() ? "Nothing was saved." : text);
		} finally {
			pbl_cls_Document.pbl_stc_vid_closeOpen();
		}
	}

	/** was pbl_bln_submitUnRegisteredConsumers(p_obj_UserData, int_Act_ID) */
	public boolean pbl_bln_submitUnRegisteredConsumers(pbl_cls_NewApplicationDocument p_obj_UserData, int int_Act_ID) {
		if (!p_obj_UserData.pbl_bln_isNextRowAvailable(T_CP136D)) {
			m_pvt_str_Errors = "Customer Information Record Not Found !";
			return false;
		}
		ArrayList<Integer> obj_ErrorList = pbl_bln_ValidateUnRegisteredConsumers(p_obj_UserData);
		if (obj_ErrorList.size() != 0)
			return false;
		boolean bln_InsertResult = p_obj_UserData.pbl_bln_InsertUnRegisteredConsumers(int_Act_ID);
		if (bln_InsertResult)
			bln_InsertResult = p_obj_UserData.pbl_bln_DeleteFromUnRegisteredConsumers(int_Act_ID);
		if (bln_InsertResult)
			bln_InsertResult = p_obj_UserData.pbl_bln_CommitTransaction(); // Compiere ignored the commit result
		else
			p_obj_UserData.pbl_bln_RollbackTransaction();
		return bln_InsertResult;
	}

	private static String err(int code) {
		return ErrorDescription.pbl_stc_getCompleteErrorDesc(code);
	}

	/** was pbl_bln_ValidateUnRegisteredConsumers(p_obj_UserData): error codes; the texts go to m_pvt_str_Errors */
	public ArrayList<Integer> pbl_bln_ValidateUnRegisteredConsumers(pbl_cls_NewApplicationDocument p_obj_UserData) {
		ErrorDescription.pbl_bln_PrepareErrors();
		ArrayList<Integer> al = new ArrayList<>();
		StringBuilder str_ErrorList = new StringBuilder();
		String t = T_CP136D;
		try {
			String str_RefNo = p_obj_UserData.pbl_str_getData(t, "REFERENCENO");
			String str_Trf = p_obj_UserData.pbl_str_getData(t, "TARIFF");
			int int_Months = Integer.parseInt(p_obj_UserData.pbl_str_getData(t, "PERIOD_IN_MONTHS"));
			int int_UnitsCharged = Integer.parseInt(p_obj_UserData.pbl_str_getData(t, "UNITS_CHARGED"));
			int int_AmountCharged = Integer.parseInt(p_obj_UserData.pbl_str_getData(t, "AMOUNT_CHARGED"));
			int int_f_id_enter = Integer.parseInt(p_obj_UserData.pbl_str_getData(t, "FEEDER_CODE"));
			String str_NIC = p_obj_UserData.pbl_str_getData(t, "NIC");
			String str_Name = p_obj_UserData.pbl_str_getData(t, "CONSUMER_NAME");
			String str_RelType = p_obj_UserData.pbl_str_getData(t, "RELATIONTYPE");
			String str_RelName = p_obj_UserData.pbl_str_getData(t, "RELATION_NAME");
			String str_Address = p_obj_UserData.pbl_str_getData(t, "ADDRESSLINE1");
			String str_NeighborRefNo = p_obj_UserData.pbl_str_getData(t, "NEIGHBORREFERENCENO");
			String str_doc_Id = p_obj_UserData.pbl_str_getData(t, "ACR_DOC_ID_REF");

			// feeder must belong to the OU of the new reference no (middle part)
			p_obj_UserData.prt_vid_setQuery("select count(*) From tbl_md_feeders where f_Id =  " + int_f_id_enter + " "
					+ "and f_ou_id_Ref in ( SUBSTR('" + str_RefNo + "',INSTR('" + str_RefNo + "', '-') + 1,INSTR('" + str_RefNo
					+ "', '-', 1, 2) - INSTR('" + str_RefNo + "', '-') - 1) ) ");
			if (Integer.parseInt(p_obj_UserData.pbl_bln_executeQuery(1)) == 0)
				add(al, str_ErrorList, 2326);

			int int_BID = -1;
			int int_OUID = -1;
			int int_CNo = -1;

			// neighbour reference no
			cls_ReferenceNo_Parser obj_parser = new cls_ReferenceNo_Parser(str_NeighborRefNo);
			int int_Ref_result = obj_parser.pbl_int_ParseIDs(1);
			if (1 == int_Ref_result)
				add(al, str_ErrorList, 2022);
			else if (2 == int_Ref_result || 3 == int_Ref_result)
				add(al, str_ErrorList, 2149);
			else if (4 == int_Ref_result || 5 == int_Ref_result)
				add(al, str_ErrorList, 2150);
			else if (6 == int_Ref_result)
				add(al, str_ErrorList, 2151);
			else if (7 == int_Ref_result || 8 == int_Ref_result)
				add(al, str_ErrorList, 2025);
			else {
				int int_BID_n = obj_parser.m_int_BID;
				int int_OUID_n = obj_parser.m_int_OUID;
				int int_CNo_n = obj_parser.m_int_ConsumerNo;
				if (-1 == int_BID_n)
					add(al, str_ErrorList, 2027);
				if (-1 == int_OUID_n)
					add(al, str_ErrorList, 2029);
				if (-1 != int_BID_n && -1 != int_OUID_n) {
					int_Ref_result = new cls_ReferenceNumber(int_BID_n, int_OUID_n, int_CNo_n).pbl_int_IsValidNieghborReferenceNo();
					if (int_Ref_result != 0)
						add(al, str_ErrorList, int_Ref_result);
					else if (int_OUID != -1 && int_OUID != int_OUID_n) // sic: int_OUID is still -1 here
						add(al, str_ErrorList, 2146);
				}
			}

			if (str_NeighborRefNo.equals(str_RefNo))
				add(al, str_ErrorList, 2172);

			if (str_NIC == null)
				str_NIC = "00000-0000000-0";

			// new reference no
			cls_ReferenceNo_Parser obj_parser_new = new cls_ReferenceNo_Parser(str_RefNo);
			int int_new_result = obj_parser_new.pbl_int_ParseIDs(2);
			if (1 == int_new_result)
				add(al, str_ErrorList, 2084);
			else if (2 == int_new_result || 3 == int_new_result)
				add(al, str_ErrorList, 2152);
			else if (4 == int_new_result || 5 == int_new_result)
				add(al, str_ErrorList, 2153);
			else if (6 == int_new_result)
				add(al, str_ErrorList, 2154);
			else if (7 == int_new_result || 8 == int_new_result)
				add(al, str_ErrorList, 2038);
			else {
				int_BID = obj_parser_new.m_int_BID;
				int_OUID = obj_parser_new.m_int_OUID;
				int_CNo = obj_parser_new.m_int_ConsumerNo;
				p_obj_UserData.prt_vid_setQuery("Select count(*) from tbl_customer where ucust_doc_id_Ref <> NVL(" + str_doc_Id + ",0) AND ucust_b_id_Ref = "
						+ int_BID + " and ucust_ou_id_Ref = " + int_OUID + " and ucust_consumerno = " + int_CNo);
				if (Integer.parseInt(p_obj_UserData.pbl_bln_executeQuery(1)) > 0)
					add(al, str_ErrorList, 2040);
				p_obj_UserData.prt_vid_setQuery("Select count(*) from tbl_md_customers where cust_b_id_Ref = " + int_BID + " and cust_ou_id_Ref = "
						+ int_OUID + " and cust_consumerno = " + int_CNo);
				if (Integer.parseInt(p_obj_UserData.pbl_bln_executeQuery(1)) > 0)
					add(al, str_ErrorList, 2040);
				if (-1 == int_BID)
					add(al, str_ErrorList, 2027);
				if (-1 == int_OUID)
					add(al, str_ErrorList, 2029);
				if (-1 != int_BID && -1 != int_OUID) {
					cls_ReferenceNumber obj_Refno = new cls_ReferenceNumber(int_BID, int_OUID, int_CNo);
					int int_BatchResult = new cls_BatchNumber(int_BID).pbl_int_CheckBatchExistence();
					if (int_BatchResult != 0)
						add(al, str_ErrorList, int_BatchResult);
					int int_OUResult = new cls_OperationUnit(int_OUID).pbl_int_CheckOUExistence();
					if (int_OUResult != 0)
						add(al, str_ErrorList, int_OUResult);
					if (int_BatchResult == 0 && int_OUResult == 0) {
						int int_result = obj_Refno.pbl_int_IsReferenceNoActiveInMasterData();
						if (int_result != 0)
							add(al, str_ErrorList, int_result);
						else {
							int_result = obj_Refno.pbl_int_IsReferenceNoActiveInFormData();
							if (int_result != 0)
								add(al, str_ErrorList, int_result);
						}
					}
				}
				String str_ConsumerNO = Integer.toString(int_CNo);
				if (str_ConsumerNO.length() == 7) {
					if (!str_ConsumerNO.substring(0, 3).equals("888"))
						add(al, str_ErrorList, 2548);
				} else
					add(al, str_ErrorList, 2039);
			}

			if (str_Trf != null && !str_Trf.trim().equals("")) {
				try {
					Integer.parseInt(str_Trf);
				} catch (Exception e) {
					add(al, str_ErrorList, 2037);
				}
			} else
				add(al, str_ErrorList, 2020);

			if (str_Name == null || str_Name.trim().equals(""))
				add(al, str_ErrorList, 2019);
			if (int_Months == 0)
				add(al, str_ErrorList, 2549);
			if (int_UnitsCharged == 0 || int_UnitsCharged < 0)
				add(al, str_ErrorList, 2550);
			if (int_AmountCharged == 0 || int_AmountCharged < 0)
				add(al, str_ErrorList, 2551);
			if (str_RelType != null && !str_RelType.trim().equals("") && !str_RelType.trim().equals("0")
					&& (str_RelName == null || str_RelName.trim().equals("")))
				add(al, str_ErrorList, 2123);
			if (str_Address == null || str_Address.trim().equals(""))
				add(al, str_ErrorList, 2035);

			// amount must equal the segregated bill of the units for any active (non 888) customer of the tariff in this batch / OU
			p_obj_UserData.prt_vid_setQuery("Select cust_Id ,  NVL(ca_billcyc_id_ref ,(select billcyc_id From tbl_md_billingcycles where billcyc_iscurrent = 1)) "
					+ "as billcyc_id from tbl_md_customers  INNER JOIN tbl_md_customeraccount ON CA_CUST_ID_rEF = CUST_ID   where cust_trf_id_Ref = "
					+ str_Trf + "   and  cust_status = 1 and cust_b_id_Ref = " + int_BID + " " + "and cust_ou_id_Ref = " + int_OUID
					+ " and lpad(cust_consumerno,7,0) not like '888%' and rownum = 1   ");
			int int_any_cust_id = Integer.parseInt(p_obj_UserData.pbl_bln_executeQuery(1));
			int int_billcyc_id = Integer.parseInt(p_obj_UserData.pbl_bln_executeQuery(2));
			p_obj_UserData.prt_vid_setQuery(" SELECT \n   ROUND(NVL(ED_CHRG,0) + NVL(GST_CHRG,0) + NVL(LPS_CHRG,0)   + NVL(FIX_CHRG,0)   + NVL(VAR_CHRG,0)   "
					+ "+ NVL(SEASONAL_CHRG,0)  + NVL(IT_SUR,0) + NVL(E_TAX,0) + NVL(F_TAX,0) + NVL(ADV_ITAX,0) + NVL(RETAILER_STAX,0)  + NVL(FCSUR,0) "
					+ "+ NVL(AQTA3,0) + NVL(AQTA4,0) + NVL(ISP2_RELIEF,0) + NVL(AQTA5,0) + NVL(ISP2_AQTA5,0)   + NVL(AQTA7,0)    + NVL(ISP2_AQTA7,0)"
					+ "+ NVL(WDI25_VAR,0) + NVL(WDI25_FC,0) + NVL(WDI25_AQTA,0)) as total   FROM TABLE(FNC_GET_SEGREGATED_BILL(  " + int_any_cust_id
					+ " ," + int_billcyc_id + ", " + int_UnitsCharged + ",0,0,  0,0,0,  0,0,0,  " + " 0,1,0,0,0,0.0,0.0,0.0,0.0,0.0,1,'A' ,  0,0,0 , 0 )) ");
			int int_amount = Integer.parseInt(p_obj_UserData.pbl_bln_executeQuery(1));
			if (int_amount != int_AmountCharged) {
				str_ErrorList.append("\nError (3637):- The amount should equal to " + int_amount + " for units (" + int_UnitsCharged
						+ ") \n so recalculate and submit");
				al.add(3637);
			}

			int int_NIC_Result = new cls_NICNumber(str_NIC).pbl_int_PerformCheck();
			if (int_NIC_Result != 0)
				add(al, str_ErrorList, int_NIC_Result);
		} catch (Exception p_obj_ex) {
			log.warning("Un Registered Consumers validation: " + p_obj_ex);
			add(al, str_ErrorList, 2556);
		}

		if (str_ErrorList.toString().trim().length() > 0) {
			flag = false;
			m_pvt_str_Errors = str_ErrorList.toString();
		} else
			m_pvt_str_Errors = "Valid User Information";
		return al;
	}

	private static void add(ArrayList<Integer> al, StringBuilder text, int code) {
		text.append("\n").append(err(code));
		al.add(code);
	}
}
