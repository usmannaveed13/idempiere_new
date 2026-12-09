package com.lesco.process.util.cu;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;

import org.compiere.util.CLogger;
import org.compiere.util.DB;

import com.lesco.process.process.cm.MDI_MRChecks;
import com.lesco.process.process.cm.MRChecks;
import com.lesco.process.process.cm.cls_OutCome;
import com.lesco.process.process.cm.pbl_cls_Document;

/**
 * Port of Compiere <code>org.compiere.lesco.pbl_cls_TariffLoadDocument</code> (E:\lesco, 6107 lines), window 1000383 "Change of
 * Tariff/Load" (document type 12). Same SQL as Compiere; it extends the ported pbl_cls_Document, so the window rows are read the same way
 * (pbl_str_getData on the tables the state manager added) and all statements of one button run in one transaction.
 * <ul>
 * <li>pbl_bln_InsertTariffLoadData (line 25): Submit. Fresh document (TBL_DOC_INDEX insert, version 0 = master data + version 1) or
 * re-submit of a document with status Editing Allowed (TBL_DOC_INDEX update, next version): TBL_CUSTOMER, TBL_CONNECTIONINFO,
 * TBL_MISCINFO, TBL_PERSONALINFO, TBL_DOC_ENTITIES, TBL_DOC_HISTORY, TBL_BANKGURANTEE, TBL_BILLINSTALLMENT (capital cost 12 / security
 * 13), TBL_OTHERCHARGESDETAILS, TBL_STREETLIGHTDETAIL / INFO (tariff codes 72 / 73) and, when "Meter Changed" is ticked, the removed
 * meters (TBL_MRDETAIL / TBL_MRMETERDETAIL / TBL_MRERRORS with the MR checks) and the installed meters (TBL_METERDETAILS)</li>
 * <li>pbl_bln_DelFromTariffLoad (line 5972): delete the window rows of one CU_NAMECONTACTS_DETAIL_ID</li>
 * <li>pbl_bln_CopyTariffLoadFromCustID / pbl_bln_ApproveTariffLoad / pbl_bln_ApproveTariffLoad_Post: delegated to
 * com.lesco.process.util.cu.tariff.TariffLoadCopy / TariffLoadApprove</li>
 * </ul>
 * Not ported: pbl_bln_ClearTariffLoadWindow (commented out in the Compiere source, and its only callers are commented out too).
 * <p>
 * Intended differences: text values are quoted with ' doubled (pvt_MakeQueryValue / q); open ResultSets are replaced by statements that are
 * closed at once; an exception anywhere in the insert returns false (Compiere: false from its own catch, or false from the catch of
 * CUTariffLoadStateManager.pbl_bln_submitTariffLoad for the part before its try - same result).
 * <p>
 * Kept as in Compiere (see the comments in the code): UCI_CABLEOPERATOR is always 1; the second MDI_MRChecks call binds to the
 * (..., corrMonthUnits, setno, DOCID) constructor; a fresh document gets DOC_OU_ID_REF = the NEW sub-division (re-submit: the old one); the
 * version-0 street light info is written only when the customer has NO master street light row (with empty values); DOCE_F_ID_REF is 0.
 */
public class pbl_cls_TariffLoadDocument extends pbl_cls_Document {

	private static final CLogger log = CLogger.getCLogger(pbl_cls_TariffLoadDocument.class);

	public static final String T_DETAIL = "cu_namecontacts_detail";
	public static final String T_BUTTONS = "cu_tariff_buttons";
	private static final String MD = "tbl_md_customers";
	private static final String CI = "cu_connectioninfo";
	private static final String CC = "cu_capitalcost";

	public int m_int_recID = 0;
	public int m_int_UserID = -1;
	public String AproveError = "";

	public pbl_cls_TariffLoadDocument(int userId) {
		m_int_UserID = userId;
	}

	public pbl_cls_TariffLoadDocument() {
	}

	private String d(String table, String col) {
		return super.pbl_str_getData(table, col);
	}

	private String md(String col) {
		return super.pbl_str_getData(MD, col);
	}

	private String ci(String col) {
		return super.pbl_str_getData(CI, col);
	}

	// ---------------------------------------------------------------- delegated (other classes of the port)

	/** was pbl_bln_CopyTariffLoadFromCustID (panel button 1000412) */
	public boolean pbl_bln_CopyTariffLoadFromCustID(int custId) {
		return com.lesco.process.util.cu.tariff.TariffLoadCopy.pbl_bln_CopyTariffLoadFromCustID(this, custId);
	}

	/** was pbl_bln_ApproveTariffLoad */
	public boolean pbl_bln_ApproveTariffLoad(int docId) {
		return com.lesco.process.util.cu.tariff.TariffLoadApprove.pbl_bln_ApproveTariffLoad(this, docId);
	}

	/** was pbl_bln_ApproveTariffLoad_Post */
	public boolean pbl_bln_ApproveTariffLoad_Post(pbl_cls_Document d, int docId) {
		return com.lesco.process.util.cu.tariff.TariffLoadApprove.pbl_bln_ApproveTariffLoad_Post(this, d, docId);
	}

	// ---------------------------------------------------------------- Submit

	/**
	 * was pbl_bln_InsertTariffLoadData(int_record_id) (line 25): the statements of the Submit, added to the open transaction.
	 * int_record_id = CU_NAMECONTACTS_DETAIL_ID of the window (for the bank guarantee rows).
	 */
	public boolean pbl_bln_InsertTariffLoadData(int int_record_id) {
		try {
			return insert(int_record_id);
		} catch (Exception e) {
			log.log(Level.WARNING, "InsertTariffLoadData " + int_record_id, e);
			return false;
		}
	}

	private boolean insert(int int_record_id) throws Exception {
		int int_DocID = super.pbl_int_getNextDocID(); // Compiere: a document id is taken also for a re-submit
		int int_Version = 1;
		int int_TL_DocT_ID = 12;
		int int_Submitted_DocS_ID = 18;
		int int_EA_DocS_ID = 7;
		int int_Submit_Action_ID = pbl_cls_DBChecks.pbl_stc_str_getIntFromStringValue("tbl_doc_actions", "doca_id", "doca_name", "Submit");

		int int_Curr_DOC_ID = 0;
		int int_Curr_DOCS_ID = 0;
		String str_DOCID = d(T_BUTTONS, "DOCID");
		String str_DOC_STATUS = d(T_BUTTONS, "STATUS");
		try {
			if (null != str_DOCID && !(str_DOCID.trim().equals("")))
				int_Curr_DOC_ID = Integer.parseInt(str_DOCID);
			if (null != str_DOC_STATUS && !(str_DOC_STATUS.trim().equals("")))
				int_Curr_DOCS_ID = pbl_cls_DBChecks.pbl_stc_str_getIntFromStringValue("tbl_doc_status", "docs_id", "docs_name", str_DOC_STATUS);
		} catch (Exception exp) {
			log.log(Level.WARNING, "buttons", exp);
		}

		// Compiere: bank guarantee id of the current cu_trf_bg row (a new MBG_ID_SEQ value when 0); reassigned per row further down
		int int_bg_id = Integer.parseInt(d("cu_trf_bg", "BG_EXIST_1"));
		if (int_bg_id == 0) {
			super.prt_vid_setQuery(" select MBG_ID_SEQ.NEXTVAL from dual");
			int_bg_id = Integer.parseInt(super.pbl_bln_executeQuery(1));
		}

		String str_CustID = md("CUST_ID");
		String str_ConnType_old = md("CUST_CONNECTIONTYPE");
		String str_ParentLink_ID = d(T_DETAIL, "cu_namecontacts_detail_id");
		String str_EXECUTIONDATE = ci("EXECUTIONDATE");
		int int_ConnType_old = 0;
		if (null != str_ConnType_old)
			int_ConnType_old = Integer.parseInt(str_ConnType_old);
		int int_TrfCode = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("select trf_code from tbl_md_tariffs where trf_id=" + ci("TARIFF"));

		CuChecks.RefNo obj_parser_old = new CuChecks.RefNo(d("CU_NAMECONTACTS_DETAIL", "REFERENCENO"));
		int int_old_result = obj_parser_old.pbl_int_ParseIDs(2);
		int int_BID_old = 0, int_OUID_old = 0, int_CNo_old = 0;

		// meter status locked: no submit (Compiere returned false without a message)
		Map<String, Object> lock = pbl_cls_DBChecks
				.pbl_stc_map_firstRow("Select CA_LockedAge from tbl_md_customerAccount where ca_cust_id_ref = " + str_CustID);
		if (lock != null && pbl_cls_DBChecks.getInt(lock, "CA_LOCKEDAGE") > 0)
			return false;

		if (0 == int_old_result) {
			int batch = obj_parser_old.m_int_BID;
			int SubDiv = obj_parser_old.m_int_OUID;
			int_CNo_old = obj_parser_old.m_int_ConsumerNo;
			Map<String, Object> ids = pbl_cls_DBChecks.pbl_stc_map_firstRow(
					"SELECT b_id,ou_id FROM tbl_md_batches,tbl_md_operationunits WHERE b_no= " + batch + " and ou_code = " + SubDiv + "");
			if (ids != null) {
				int_BID_old = pbl_cls_DBChecks.getInt(ids, "B_ID");
				int_OUID_old = pbl_cls_DBChecks.getInt(ids, "OU_ID");
			}
		} else {
			return false; // invalid old reference number
		}

		int int_BID = 0, int_OUID = 0, int_CNo = 0;
		CuChecks.RefNo obj_parser_new = new CuChecks.RefNo(ci("ReferenceNo"));
		if (0 == obj_parser_new.pbl_int_ParseIDs(2)) {
			int_BID = obj_parser_new.m_int_BID;
			int_OUID = obj_parser_new.m_int_OUID;
			int_CNo = obj_parser_new.m_int_ConsumerNo;
		} else {
			return false; // invalid new reference number
		}

		boolean edited;
		if (int_Curr_DOC_ID > 0 && int_Curr_DOCS_ID == int_EA_DocS_ID) {
			edited = true;
			int_Version = 1 + pbl_cls_DBChecks.pbl_stc_int_getStatus("tbl_doc_index", "DOC_CURRENTVERSION", "doc_id", int_Curr_DOC_ID);
			int_DocID = int_Curr_DOC_ID;
		} else if (int_Curr_DOC_ID == 0 && int_Curr_DOCS_ID == 0) {
			edited = false;
		} else {
			return false; // Error: Unknown Doc_ID / Status
		}

		int connectionType_New = Integer.parseInt(ci("CONNECTIONTYPE"));
		double load_New = Double.parseDouble(ci("LOAD"));
		if (!edited)
			load_New = Math.ceil(load_New); // Compiere: ceil only for a fresh document (no effect on the > 500 test)
		if (connectionType_New == 2 && load_New > 500)
			connectionType_New = 3;

		int int_DT_Feeder_ID = 0; // Compiere: the feeder lookup is commented out, DOCE_F_ID_REF stays 0
		int int_IsStreetLight = 0;
		if (72 == int_TrfCode || 73 == int_TrfCode)
			int_IsStreetLight = 1;

		// ---- customer / connection info (current version)
		String str_InsertQuery1 = customer(int_DocID, str_CustID, "" + connectionType_New, "" + int_BID, "" + int_OUID, "" + int_CNo,
				"" + int_Version);
		String str_InsertQuery2 = "Insert into tbl_connectioninfo (" + "UCI_DOC_ID_REF," + "UCI_CUST_ID_REF," + "UCI_TRF_ID_REF," + "UCI_LOAD,"
				+ "UCI_F_ID_REF," + "UCI_SUPPLYPOINTS," + "UCI_SEASONALCODE_REF," + "UCI_INCOMETAXCODE_REF," + "UCI_ELECTRICITYDUTY,"
				+ "UCI_APPNO," + "UCI_ISSTREETLIGHT," + "UCI_VERSION," + "UCI_DATEOFCONNECTION," + "UCI_DT_ID_REF," + "UCI_SEASONALAGE,"
				+ "UCI_CABLEOPERATOR" + ") Values(" + int_DocID + "," + str_CustID + "," + q(ci("TARIFF")) + "," + q(ci("LOAD")) + ","
				+ "(select distinct cust_f_id_ref from tbl_md_customers where cust_id=" + str_CustID + ")" + "," + q(ci("SUPPLYPOINTS")) + ","
				+ q(ci("SEASONALCODE")) + "," + q(ci("INCOMETAXCODE")) + "," + q(ci("ELECTRICITYDUTY")) + "," + q(ci("APPNO")) + ","
				+ int_IsStreetLight + "," + int_Version + "," + "to_Date('" + md("CUST_DATEOFCONNECTION") + "','YYYY-MM-DD')," + md("CUST_DT_ID_REF")
				+ "," + md("CUST_SEASONANAGE") + "," + cableOperator() + "" + ")";

		// ---- bank guarantee rows
		Bg bg = bankGuarantees(int_record_id, int_DocID, str_CustID, int_Version, !edited);

		String str_Total_Sec = "null";
		String Sec_date = bg.secDate;
		if (bg.bankGuarantee != 1) {
			str_Total_Sec = q(d(CC, "TOTAL_S"));
			Sec_date = q(d(CC, "DOWNPAYMENTDATE_S"));
		}
		String str_Total_CC = q(d(CC, "TOTAL_CC"));
		String str_Total_OC = q(d("cu_tariff_othercharges", "TOTALOTHERCHARGES"));
		if (str_Total_Sec.equals("null"))
			str_Total_Sec = "0";
		if (str_Total_CC.equals("null"))
			str_Total_CC = "0";
		if (str_Total_OC.equals("null"))
			str_Total_OC = "0";
		String str_InsertQuery3 = "Insert into tbl_miscinfo (" + "UMI_DOC_ID_REF," + "UMI_CUST_ID_REF," + "UMI_METERRENT," + "UMI_SERVICERENT,"
				+ "UMI_TOTALOTHERCHARGES," + "UMI_TOTALSECURITY," + "umi_totalBG," + "umi_isPartailBG," + "UMI_SECURITYDATE,"
				+ "UMI_TOTALCAPITALCOST," + "UMI_VERSION," + "UMI_PRESENTOCCUPANT," + "UMI_SCC_ID_REF," + "UMI_GDC_ID_REF," + "UMI_CTA_ID_REF,"
				+ "UMI_NOOFTVSETS," + "UMI_NOOFACS," + "UMI_FATAPATACODE" + ") Values(" + int_DocID + "," + str_CustID + "," + q(ci("METERRENT"))
				+ "," + q(ci("SERVICERENT")) + "," + str_Total_OC + "," + str_Total_Sec + "," + bg.total + "," + bg.isPartialBG + "," + "to_date("
				+ Sec_date + ",'YYYY-MM-DD')," + str_Total_CC + "," + int_Version + "," + q(md("CUST_PRESENTOCCUPANT")) + ","
				+ q(ci("STANDARDCLASSIFICATIONCODE")) + "," + md("CUST_GDC_ID_REF") + "," + md("CUST_CTA_ID_REF") + "," + md("CUST_NOOFTVSETS")
				+ "," + md("CUST_NOOFACS") + "," + md("CUST_FATAPATACODE") + "" + ")";
		String str_InsertQueryPI = personalInfo(int_DocID, "" + int_Version);

		// ---- other charges (fresh document: first the master charges as version 0)
		ArrayList<String> al_OCD_Quries = new ArrayList<>();
		if (!edited) {
			if (super.pbl_bln_addNewTable("tbl_md_customerothercharges",
					"select * from tbl_md_customerothercharges where COC_CUST_ID_REF=" + str_CustID)) {
				while (super.pbl_bln_isNextRowAvailable("tbl_md_customerothercharges")) {
					int int_Amount = 0;
					try {
						int_Amount = Integer.parseInt(d("tbl_md_customerothercharges", "COC_OTHERCHARGESAMOUNT"));
					} catch (Exception ex) {
						// Compiere: amount stays 0
					}
					if (int_Amount > 0)
						al_OCD_Quries.add("insert into tbl_otherchargesdetails(" + "UCOCD_DOC_ID_REF," + "UCOCD_CUST_ID_REF," + "UCOCD_OC_ID_REF,"
								+ "UCOCD_OTHERCHARGESAMOUNT," + "UCOCD_VERSION" + ") values(" + int_DocID + "," + str_CustID + ","
								+ q(d("tbl_md_customerothercharges", "COC_OC_ID_REF")) + "," + int_Amount + "," + "0" + ")");
				}
			}
		}
		int int_TOC = 0;
		try {
			int_TOC = Integer.parseInt(d("cu_tariff_othercharges", "TOTALOTHERCHARGES"));
		} catch (Exception e) {
			// Compiere: 0
		}
		if (int_TOC > 0) {
			while (super.pbl_bln_isNextRowAvailable("cu_tariff_othercharges_detail")) {
				int int_Amount = 0;
				try {
					int_Amount = Integer.parseInt(d("cu_tariff_othercharges_detail", "AMOUNT"));
				} catch (Exception ex) {
					// Compiere: 0
				}
				if (int_Amount > 0)
					al_OCD_Quries.add("insert into tbl_otherchargesdetails(" + "UCOCD_DOC_ID_REF," + "UCOCD_CUST_ID_REF," + "UCOCD_OC_ID_REF,"
							+ "UCOCD_OTHERCHARGESAMOUNT," + "UCOCD_VERSION" + ") values(" + int_DocID + "," + str_CustID + ","
							+ q(d("cu_tariff_othercharges_detail", "TITLE")) + "," + int_Amount + "," + int_Version + ")");
			}
		}

		// ---- capital cost (installment type 12) / security (13)
		String str_InsertQuerya = null;
		if (d(CC, "CAPITALCOSTINVOLVED") != null && d(CC, "CAPITALCOSTINVOLVED").equalsIgnoreCase("Y"))
			str_InsertQuerya = billInstallment(int_DocID, "DOWNPAYMENT_CC", "INSTALLMENT_CC", "AMOUNTPERINSTALLMENT_CC", "DOWNPAYMENTDATE_CC",
					"BANKCODE_CC", "12", str_CustID, int_Version);
		String str_InsertQueryb = null;
		if (d(CC, "SECURITYINVOLVED") != null && d(CC, "SECURITYINVOLVED").equalsIgnoreCase("Y"))
			str_InsertQueryb = billInstallment(int_DocID, "DOWNPAYMENT_S", "INSTALLMENT_S", "AMOUNTPERINSTALLMENT_S", "DOWNPAYMENTDATE_S",
					"BANKCODE_S", "13", str_CustID, int_Version);

		// ---- street light (tariff codes 72 / 73)
		ArrayList<String> al_SLD_Quries = new ArrayList<>();
		if (1 == int_IsStreetLight) {
			int int_GrandTotalWattage = 0;
			super.pbl_bln_addNewTable("cu_tariff_streetlight", "SELECT * FROM cu_tariff_streetlight WHERE cu_namecontacts_detail_id=" + str_ParentLink_ID);
			int int_SLD_counter = 0;
			while (super.pbl_bln_isNextRowAvailable("cu_tariff_streetlight") && (int_SLD_counter < 15)) {
				int_SLD_counter++;
				String str_W = d("cu_tariff_streetlight", "WATTAGE");
				int int_W = 0;
				if (null != str_W)
					int_W = Integer.parseInt(str_W);
				String str_TW = d("cu_tariff_streetlight", "TOTALWATTAGE");
				int int_TW = 0;
				if (null != str_TW)
					int_TW = Integer.parseInt(str_TW);
				if (int_TW > 0) {
					al_SLD_Quries.add("Insert into tbl_streetlightdetail (" + "UCSLD_ID," + "UCSLD_DOC_ID_REF," + "UCSLD_CUST_ID_REF,"
							+ "UCSLD_WC_ID_REF," + "UCSLD_WAPDABULB," + "UCSLD_LOCALBODYBULB," + "UCSLD_LOCALBODYTUBE," + "UCSLD_LOCALBODYLAMP,"
							+ "UCSLD_TOTALWATTAGE," + "UCSLD_REMARKS," + "UCSLD_VERSION) values(" + "0," + int_DocID + "," + str_CustID + ","
							+ int_W + "," + pvt_NullToZero(d("cu_tariff_streetlight", "WAPDABULB")) + ","
							+ pvt_NullToZero(d("cu_tariff_streetlight", "LOCALBODYBULB")) + ","
							+ pvt_NullToZero(d("cu_tariff_streetlight", "LOCALBODYTUBE")) + ","
							+ pvt_NullToZero(d("cu_tariff_streetlight", "LOCALBODYLAMP")) + "," + int_TW + ","
							+ q(d("cu_tariff_streetlight", "REMARKS")) + "," + int_Version + ")");
					int_GrandTotalWattage += int_TW;
				}
			}
			String str_Rate = getDescription(
					"select slc_rate from tbl_md_streetlightcategory where slc_id=" + d("cu_tariff_category", "STREETLIGHTCATEGORY"));
			al_SLD_Quries.add("insert into tbl_streetlightinfo (" + "UCSLI_DOC_ID_REF," + "UCSLI_CUST_ID_REF," + "UCSLI_LENGTH,"
					+ "UCSLI_SLC_ID_REF," + "UCSLI_LINERATE," + "UCSLI_GRANDTOTALWATTAGE," + "UCSLI_VERSION) values(" + int_DocID + ","
					+ str_CustID + "," + d("cu_tariff_category", "LINELENGTH") + "," + d("cu_tariff_category", "STREETLIGHTCATEGORY") + ","
					+ q(str_Rate) + "," + int_GrandTotalWattage + "," + int_Version + ")");
			if (!edited) {
				if (!super.pbl_bln_addNewTable("tbl_md_customerstreetlightinfo",
						"select * from tbl_md_customerstreetlightinfo where csli_cust_id_ref=" + str_CustID))
					return false; // Could not add Customer Table in Document
				// kept as in Compiere: the version-0 row is written only when the customer has NO master street light info; the table is
				// then already closed, so all its values are null
				if (!(super.pbl_bln_isNextRowAvailable("tbl_md_customerstreetlightinfo")))
					al_SLD_Quries.add("insert into tbl_streetlightinfo (" + "UCSLI_DOC_ID_REF," + "UCSLI_CUST_ID_REF," + "UCSLI_LENGTH,"
							+ "UCSLI_SLC_ID_REF," + "UCSLI_LINERATE," + "UCSLI_GRANDTOTALWATTAGE," + "UCSLI_VERSION) values(" + int_DocID + ","
							+ str_CustID + "," + d("tbl_md_customerstreetlightinfo", "CSLI_LENGTH") + ","
							+ d("tbl_md_customerstreetlightinfo", "CSLI_SLC_ID_REF") + "," + d("tbl_md_customerstreetlightinfo", "CSLI_LINERATE")
							+ "," + d("tbl_md_customerstreetlightinfo", "CSLI_GRANDTOTALWATTAGE") + "," + "0)");
			}
		}

		// ---- document index / entities / history
		String str_DocIndex, str_DocEntities;
		if (edited) {
			str_DocIndex = "Update TBL_DOC_INDEX Set " + "DOC_DOCS_ID_REF=" + int_Submitted_DocS_ID + "," + "DOC_OU_ID_REF=" + int_OUID_old + ","
					+ "DOC_EXECUTIONDATE=to_date('" + str_EXECUTIONDATE + "','YYYY-MM-DD')," + "doc_usr_id_ref= " + m_int_UserID
					+ ",DOC_LASTACTION_TIMESTAMP= systimestamp," + "DOC_CURRENTVERSION=" + int_Version + " WHERE DOC_ID=" + int_DocID;
			str_DocEntities = "Update TBL_DOC_ENTITIES Set " + "DOCE_B_ID_REF=" + int_BID_old + "," + "DOCE_OU_ID_REF=" + int_OUID_old + ","
					+ "DOCE_CONSUMERNO=" + int_CNo_old + "," + "DOCE_F_ID_REF=" + int_DT_Feeder_ID + " WHERE DOCE_DOC_ID_REF  =" + int_DocID;
		} else {
			// kept as in Compiere: DOC_OU_ID_REF = sub-division of the NEW reference no (history / entities: the old one)
			str_DocIndex = "Insert into TBL_DOC_INDEX (" + "DOC_ID," + "DOC_DOCT_ID_REF," + "DOC_DOCS_ID_REF," + "DOC_OU_ID_REF,"
					+ "DOC_EXECUTIONDATE," + "DOC_USR_ID_REF," + "DOC_BILLCYC_ID_REF," + "DOC_CURRENTVERSION," + "DOC_LASTACTION_TIMESTAMP,"
					+ "DOC_ISPOSTED) VALUES (" + int_DocID + "," + int_TL_DocT_ID + "," + int_Submitted_DocS_ID + "," + int_OUID + ","
					+ "to_date('" + str_EXECUTIONDATE + "','YYYY-MM-DD')," + "" + m_int_UserID + ","
					+ "(select billcyc_id FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1)," + int_Version + "," + "systimestamp ," + "0)";
			str_DocEntities = "Insert into TBL_DOC_ENTITIES (" + "DOCE_DOC_ID_REF," + "DOCE_CUST_ID_REF," + "DOCE_DEF_ID_REF," + "DOCE_B_ID_REF,"
					+ "DOCE_OU_ID_REF," + "DOCE_CONSUMERNO," + "DOCE_F_ID_REF) VALUES (" + int_DocID + "," + str_CustID + "," + "0," + int_BID_old
					+ "," + int_OUID_old + "," + int_CNo_old + "," + int_DT_Feeder_ID + ")";
		}
		String str_History = "Insert into TBL_DOC_HISTORY (" + "DOCH_DOC_ID_REF," + "DOCH_TIMESTAMP," + "DOCH_USR_ID_REF," + "DOCH_OU_ID_REF,"
				+ "DOCH_VERSION," + "DOCH_REMARKS," + "DOCH_DOCS_ID_REF," + "DOCH_DOCA_ID_REF) VALUES (" + int_DocID + "," + "sysdate," + ""
				+ m_int_UserID + "," + int_OUID_old + "," + int_Version + "," + "' Tariff and Load Submitted'," + int_Submitted_DocS_ID + ","
				+ int_Submit_Action_ID + ")";

		// ---- meters (only when "Meter Changed" is ticked)
		ArrayList<String> al_CMD_Quries = new ArrayList<>();
		ArrayList<String> al_CMD_I_Quries = new ArrayList<>();
		ArrayList<String> al_Errors_Quries = new ArrayList<>();
		String str_MeterChanged = d("cu_tariff_meterchanged", "METERCHANGED");
		if (null != str_MeterChanged && str_MeterChanged.equals("Y")) {
			removedMeters(!edited, int_ConnType_old, str_CustID, int_TrfCode, int_DocID, int_CNo, int_Version, al_CMD_Quries, al_Errors_Quries);
			if (!installedMeters(str_CustID, int_DocID, int_Version, al_CMD_I_Quries))
				return false;
		}

		// ---- execute (Compiere order)
		List<String> sql = new ArrayList<>();
		if (edited) {
			sql.add(str_InsertQuery1);
			sql.add(str_InsertQuery2);
			sql.add(str_InsertQuery3);
			sql.add(str_InsertQueryPI);
			sql.add(str_DocIndex);
			sql.add(str_DocEntities);
			sql.add(str_History);
			if (str_InsertQuerya != null)
				sql.add(str_InsertQuerya);
			if (bg.bankGuarantee == 1)
				sql.addAll(bg.inserts);
		} else {
			sql.add(str_InsertQuery1);
			// version 0 = the master data as it is now
			sql.add(customer(int_DocID, str_CustID, md("CUST_CONNECTIONTYPE"), md("CUST_B_ID_REF"), md("CUST_OU_ID_REF"), md("CUST_CONSUMERNO"),
					"0"));
			sql.add(str_InsertQuery2);
			sql.add(connectionInfoMD(int_DocID, str_CustID));
			sql.add(str_InsertQuery3);
			if (bg.bankGuarantee == 1)
				sql.addAll(bg.inserts);
			sql.add(miscInfoMD(int_DocID, str_CustID));
			sql.add(str_InsertQueryPI);
			sql.add(personalInfo(int_DocID, "0"));
			sql.add(str_DocIndex);
			sql.add(str_DocEntities);
			sql.add(str_History);
			if (str_InsertQuerya != null)
				sql.add(str_InsertQuerya);
		}
		if (str_InsertQueryb != null)
			sql.add(str_InsertQueryb);
		sql.addAll(al_OCD_Quries);
		sql.addAll(al_SLD_Quries);
		sql.addAll(al_CMD_Quries);
		sql.addAll(al_CMD_I_Quries);
		sql.addAll(al_Errors_Quries);

		boolean bln_IsExecuted = true;
		for (String s : sql) {
			if (bln_IsExecuted)
				bln_IsExecuted = super.pbl_bln_AddToTransaction(s);
		}
		return bln_IsExecuted;
	}

	/** UCI_CABLEOPERATOR: kept as in Compiere, which compared the quoted text with the char 'N' (never equal), so always 1 */
	private static String cableOperator() {
		return "1";
	}

	private String customer(int docId, String custId, String connType, String bId, String ouId, String cNo, String version) {
		return "Insert into tbl_customer (" + "UCUST_DOC_ID_REF," + "UCUST_ID," + "UCUST_CONNECTIONTYPE_REF," + "UCUST_B_ID_REF,"
				+ "UCUST_OU_ID_REF," + "UCUST_CONSUMERNO," + "UCUST_VERSION," + "UCUST_ISCORPORATE," + "UCUST_ISGSTEXEMPTED,"
				+ "UCUST_CORPORATE_ID," + "UCUST_ISWAPDAEMPLOYEE," + "UCUST_RURALURBAN," + "UCUST_STATUS" + ") Values(" + docId + "," + custId
				+ "," + connType + "," + bId + "," + ouId + "," + cNo + "," + version + "," + md("CUST_ISCORPORATE") + ","
				+ md("CUST_ISGSTEXEMPTED") + "," + md("CUST_CORPORATEID") + "," + md("CUST_ISWAPDAEMPLOYEE") + "," + md("CUST_RURALURBAN") + ","
				+ md("CUST_STATUS") + "" + ")";
	}

	/** was str_InsertQuery2_MD: version 0 of the connection info from the master (application no: its first letter) */
	private String connectionInfoMD(int docId, String custId) {
		String str_ap = md("CUST_APPLICATIONNO");
		str_ap = str_ap.substring(0, 1); // Compiere: an empty application no throws -> submit fails
		return "Insert into tbl_connectioninfo (" + "UCI_DOC_ID_REF," + "UCI_CUST_ID_REF," + "UCI_TRF_ID_REF," + "UCI_LOAD," + "UCI_F_ID_REF,"
				+ "UCI_DT_ID_REF," + "UCI_SUPPLYPOINTS," + "UCI_SEASONALCODE_REF," + "UCI_INCOMETAXCODE_REF," + "UCI_ELECTRICITYDUTY,"
				+ "UCI_APPNO," + "UCI_ISSTREETLIGHT," + "UCI_VERSION," + "UCI_DATEOFCONNECTION," + "UCI_SEASONALAGE," + "UCI_CABLEOPERATOR"
				+ ") Values(" + docId + "," + custId + "," + q(md("CUST_TRF_ID_REF")) + "," + q(md("CUST_LOAD")) + "," + q(md("CUST_F_ID_REF"))
				+ "," + q(md("CUST_DT_ID_REF")) + "," + q(md("CUST_SUPPLYPOINTS")) + "," + q(md("CUST_SEASONALCODE")) + ","
				+ q(md("CUST_INCOMETAXCODE")) + "," + q(md("CUST_ELECTRICITYDUTY")) + "," + q(str_ap) + "," + q(md("CUST_ISSTREETLIGHT")) + ","
				+ "0," + "to_Date('" + md("CUST_DATEOFCONNECTION") + "','YYYY-MM-DD')," + md("CUST_SEASONANAGE") + "," + cableOperator() + ""
				+ ")";
	}

	/** was str_InsertQuery3_MD: version 0 of the misc info from the master */
	private String miscInfoMD(int docId, String custId) {
		return "Insert into tbl_miscinfo (" + "UMI_DOC_ID_REF," + "UMI_CUST_ID_REF," + "UMI_METERRENT," + "UMI_SERVICERENT,"
				+ "UMI_TOTALOTHERCHARGES," + "UMI_TOTALSECURITY," + "UMI_SECURITYDATE," + "UMI_TOTALCAPITALCOST," + "UMI_VERSION,"
				+ "UMI_PRESENTOCCUPANT," + "UMI_SCC_ID_REF," + "UMI_GDC_ID_REF," + "UMI_CTA_ID_REF," + "UMI_NOOFTVSETS," + "UMI_NOOFACS,"
				+ "UMI_FATAPATACODE" + ") Values(" + docId + "," + custId + "," + q(md("CUST_METERRENT")) + "," + q(md("CUST_SERVICERENT")) + ","
				+ q(md("CUST_TOTALOTHERCHARGES")) + "," + q(md("CUST_TOTALSECURITY")) + "," + "to_date(" + q(md("CUST_SECURITY_DATE"))
				+ ",'YYYY-MM-DD')," + q(md("CUST_TOTALCAPITALCOST")) + "," + "0," + q(md("CUST_PRESENTOCCUPANT")) + ","
				+ q(ci("STANDARDCLASSIFICATIONCODE")) + "," + md("CUST_GDC_ID_REF") + "," + md("CUST_CTA_ID_REF") + "," + md("CUST_NOOFTVSETS")
				+ "," + md("CUST_NOOFACS") + "," + md("CUST_FATAPATACODE") + "" + ")";
	}

	/** was str_InsertQuery3a / 4a / 4_MD: personal info from the master (the version differs only) */
	private String personalInfo(int docId, String version) {
		return "Insert into tbl_personalinfo (" + "UPI_DOC_ID_REF," + "UPI_CUST_ID_REF," + "UPI_NAME," + "UPI_RELATIONTYPE_REF,"
				+ "UPI_RELATIONNAME," + "UPI_PHONE," + "UPI_FAX," + "UPI_CELL," + "UPI_EMAIL," + "UPI_NIC," + "UPI_GST," + "UPI_NTN,"
				+ "UPI_VERSION," + "UPI_ADDRESS1," + "UPI_ADDRESS2," + "UPI_CTY_ID_REF," + "UPI_AREA_AB_ID_REF," + "UPI_BLOCK_AB_ID_REF,"
				+ "UPI_NEIGHBOURREFNO," + "UPI_APPLICATIONDATE," + "UPI_APPLICATIONNO" + ") Values(" + docId + "," + md("cust_id") + ","
				+ q(md("CUST_NAME")) + "," + md("CUST_RELATIONTYPE") + "," + q(md("CUST_RELATIONNAME")) + "," + q(md("CUST_PHONE")) + ","
				+ q(md("CUST_FAX")) + "," + q(md("CUST_CELL")) + "," + q(md("CUST_EMAIL")) + "," + q(md("CUST_NIC")) + "," + q(md("CUST_GST"))
				+ "," + q(md("CUST_NTN")) + "," + version + "," + q(md("CUST_ADDRESS1")) + "," + q(md("CUST_ADDRESS2")) + ","
				+ q(md("CUST_CTY_ID_REF")) + "," + q(md("CUST_AREA_REF")) + "," + q(md("CUST_BLOCK_REF")) + "," + q(md("CUST_NEIGHBOURREFERENCENO"))
				+ "," + "to_Date(" + q(md("CUST_APPLICATIONDATE")) + ",'YYYY-MM-DD')," + q(md("CUST_APPLICATIONNO")) + ")";
	}

	/** TBL_BILLINSTALLMENT row of the capital cost (type 12) or the security (type 13) */
	private String billInstallment(int docId, String dp, String inst, String amount, String date, String bank, String type, String custId,
			int version) {
		return "insert into TBL_BILLINSTALLMENT(" + "UBI_DOC_ID_REF," + "UBI_DOWNPAYMENT," + "UBI_NOOFINSTALLMENT,"
				+ "UBI_AMOUNTPERINSTALLMENTS," + "UBI_PAYMENTDATE," + "UBI_BB_ID_REF," + "UBI_INSTALLMENTTYPE," + "UBI_CUST_ID_REF,"
				+ "UBI_VERSION) values(" + docId + "," + q(d(CC, dp)) + "," + q(d(CC, inst)) + "," + q(d(CC, amount)) + "," + "to_date("
				+ q(d(CC, date)) + ",'YYYY-MM-DD')," + q(d(CC, bank)) + "," + type + "," + custId + "," + version + ")";
	}

	// ---------------------------------------------------------------- bank guarantees

	private static final class Bg {
		int bankGuarantee = 0;
		int isPartialBG = 0;
		int total = 0;
		String secDate = "";
		final List<String> inserts = new ArrayList<>();
	}

	/**
	 * The bank guarantee rows of the window (cu_trf_bg, read again under the alias "cu_trf_bg_"): one row = that row, more rows = the new
	 * ones (involved / partly involved, not existing). Kept as in Compiere: once a row is partial, all following rows count as involved.
	 */
	private Bg bankGuarantees(int recordId, int docId, String custId, int version, boolean fresh) throws Exception {
		Bg bg = new Bg();
		super.prt_vid_setQuery(" SELECT count(*) fROM cu_trf_bg WHERE  cu_namecontacts_detail_id  =  " + recordId);
		int int_count_bg = Integer.parseInt(super.pbl_bln_executeQuery(1));
		if (int_count_bg == 1)
			super.pbl_bln_addNewTable("cu_trf_bg_", "Select NVL(BG_EXIST,0) BG_EXIST_1 , cu_trf_bg.*,CASE WHEN EXPIRY_DATE = (ADD_MONTHS(START_DATE,36)-1) "
					+ "Then 1 else 0 end CResult  from cu_trf_bg  where  " + " cu_namecontacts_detail_id=" + recordId);
		if (int_count_bg >= 2)
			super.pbl_bln_addNewTable("cu_trf_bg_", "Select NVL(BG_EXIST,0) BG_EXIST_1 , cu_trf_bg.*,CASE WHEN EXPIRY_DATE = (ADD_MONTHS(START_DATE,36)-1) "
					+ "Then 1 else 0 end CResult  from cu_trf_bg  where  " + " ( BG_INVOLVED = 'Y' OR PARTIAL_BG_INVOLVED = 'Y' ) AND"
					+ " NVL(BG_EXIST,0)  = 0 AND " + " cu_namecontacts_detail_id=" + recordId);
		String t = "cu_trf_bg_";
		while (super.pbl_bln_isNextRowAvailable(t)) {
			if (d(t, "PARTIAL_BG_INVOLVED") != null && d(t, "PARTIAL_BG_INVOLVED").equalsIgnoreCase("Y"))
				bg.isPartialBG = 1;
			if ((d(t, "BG_INVOLVED") != null && d(t, "BG_INVOLVED").equalsIgnoreCase("Y")) || bg.isPartialBG == 1) {
				String str_appNo = md("CUST_APPLICATIONNO");
				char char_AppNo_Letter = str_appNo.charAt(0);
				bg.bankGuarantee = 1;
				int int_bg_id = Integer.parseInt(d(t, "BG_EXIST_1"));
				if (int_bg_id == 0) {
					super.prt_vid_setQuery(" select MBG_ID_SEQ.NEXTVAL from dual");
					int_bg_id = Integer.parseInt(super.pbl_bln_executeQuery(1));
				}
				String start = d(t, "START_DATE"), expiry = d(t, "EXPIRY_DATE");
				bg.inserts.add("Insert into tbl_BANKGURANTEE (" + "BG_ID," + "BG_DOC_ID_REF," + "BG_CUST_ID_REF," + "BG_APPNO_APLHACHAR_OLD,"
						+ "BG_BANK_NAME," + "BG_AMOUNT," + "BG_STATUS," + "BG_START_DATE," + "BG_EXPIRY_DATE," + "BG_VERSION" + ") Values("
						+ int_bg_id + "," + docId + "," + custId + ",'" + (char_AppNo_Letter == '\'' ? "''" : "" + char_AppNo_Letter) + "',"
						+ q(d(t, "BANK_NAME")) + "," + d(t, "AMOUNT") + "," + "1," + " case when " + start
						+ " is null then null else to_date('" + start + "','YYYY-MM-DD') end," + " case when " + expiry
						+ " is null then null else to_date('" + expiry + "','YYYY-MM-DD') end," + version + ")");
				String str_Total_BG = d(t, "AMOUNT");
				if (!str_Total_BG.equals("null")) // Compiere: an empty text amount throws -> submit fails
					bg.total = bg.total + Integer.parseInt(str_Total_BG);
				bg.secDate = q(d(t, "START_DATE"));
			}
		}
		return bg;
	}

	// ---------------------------------------------------------------- meters

	/**
	 * Removed meters (mu_generalmeters_r_save / mu_industrialmeters_r_save, ticked rows): MR checks, TBL_MRMETERDETAIL + TBL_MRERRORS per
	 * meter, one TBL_MRDETAIL. Differences of Compiere between a fresh document and a re-submit kept: the number of sets of an industrial
	 * customer (count/max(category) vs count/3) and UMRMD_UNITSTOBEBILLED of a general meter (units to be billed vs units advanced).
	 */
	private void removedMeters(boolean fresh, int int_ConnType_old, String str_CustID, int int_TrfCode, int int_DocID, int int_CNo,
			int int_Version, List<String> al_CMD_Quries, List<String> al_Errors_Quries) {
		int int_Total_UnitsToBeBilled = 0;
		long int_UMRD_ID = getLong("SELECT  UMRD_ID.nextval FROM dual");
		String str_q;
		if (int_ConnType_old == 1)
			str_q = "select count(*) from tbl_md_customermeterdetails where cmd_cust_id_ref=" + str_CustID + " and cmd_meterstatus>=0";
		else if (fresh)
			str_q = "select count(*)/max(CMD_METERCATEGORY) from tbl_md_customermeterdetails where cmd_cust_id_ref=" + str_CustID
					+ " and cmd_meterstatus>=0";
		else
			str_q = "select count(*)/3 from tbl_md_customermeterdetails where cmd_cust_id_ref=" + str_CustID + " and cmd_meterstatus>=0";
		int int_MD_TotalSets = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery(str_q);
		boolean bln_MeterRemoved = false;

		if (int_ConnType_old == 1) {
			String t = "mu_generalmeters_r_save";
			while (super.pbl_bln_isNextRowAvailable(t)) {
				long int_UMRMD_ID = getLong("SELECT  UMRMD_ID.nextval FROM dual");
				bln_MeterRemoved = true;
				int int_CMD_Meter_ID = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("select cmd_meter_id from tbl_md_customermeterdetails where cmd_cust_id_ref="
						+ str_CustID + " and cmd_setno=" + d(t, "METER_SEQ_NO") + " and cmd_meterstatus>=0");
				int int_prv_MStatus = pbl_cls_DBChecks
						.pbl_stc_str_getIntFromSelectQuery("select cmd_meterstatus from tbl_md_CustomerMeterDetails where cmd_meter_id=" + int_CMD_Meter_ID);
				int int_MStatus = intOf(d(t, "METERSTATUS")), int_FinalMR = intOf(d(t, "FINALMR")), int_PrevMR = intOf(d(t, "PREVIOUSMR"));
				int int_MRange = intOf(d(t, "METERRANGE")), int_UA = intOf(d(t, "UNITSADVANCED")), int_MF = intOf(d(t, "MULTIPLYFACTOR"));
				int int_CID = intOf(str_CustID), int_SetNo = intOf(d(t, "METER_SEQ_NO"));
				MRChecks obj_MRC = new MRChecks(int_prv_MStatus, int_MStatus, int_FinalMR, int_PrevMR, int_MRange, int_UA, int_MF, int_TrfCode,
						int_CID, 0, int_SetNo, int_DocID);
				cls_OutCome obj_OC = obj_MRC.pbl_cls_OC_performMRChecks();
				int int_UnitsToBeBilled = obj_OC.pbl_int_getUnitsToBeBilled();
				int_Total_UnitsToBeBilled += int_UnitsToBeBilled;
				errors(obj_OC, int_UMRMD_ID, al_Errors_Quries);
				al_CMD_Quries.add("Insert into TBL_MRMeterDetail (" + "UMRMD_ID," + "UMRMD_UMRD_ID_REF," + "UMRMD_CMD_METER_ID_REF,"
						+ "UMRMD_SETNO," + "UMRMD_METERCATEGORY," + "UMRMD_PRESENTREADING," + "UMRMD_PREVIOUSREADING," + "UMRMD_METERSTATUS,"
						+ "UMRMD_UNITSADVANCED," + "UMRMD_MULTIPLYINGFACTOR," + "UMRMD_F_ID_REF," + "UMRMD_UNITSTOBEBILLED) VALUES ("
						+ int_UMRMD_ID + "," + int_UMRD_ID + "," + int_CMD_Meter_ID + "," + d(t, "METER_SEQ_NO") + "," + "1," + d(t, "FINALMR")
						+ "," + d(t, "PREVIOUSMR") + "," + d(t, "METERSTATUS") + "," + d(t, "UNITSADVANCED") + "," + d(t, "MULTIPLYFACTOR") + ","
						+ d(t, "FEEDER") + "," + (fresh ? "" + int_UnitsToBeBilled : d(t, "UNITSADVANCED")) + ")");
			}
		} else if (int_ConnType_old == 2 || int_ConnType_old == 3) {
			String t = "mu_industrialmeters_r_save";
			while (super.pbl_bln_isNextRowAvailable(t)) {
				long int_UMRMD_ID = getLong("SELECT  UMRMD_ID.nextval FROM dual");
				bln_MeterRemoved = true;
				String str_MeterType = d(t, "METERTYPE");
				String str_ResetNo_Col = "";
				String str_ResetNo_Value = "";
				String str_MDI_MR_MeterType = str_MeterType;
				if (str_MeterType != null && str_MeterType.equals("3")) {
					str_ResetNo_Col = "UMRMD_RESETNO,";
					str_ResetNo_Value = d(t, "RESETNO") + ",";
				}
				int int_CMD_Meter_ID = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("select cmd_meter_id from tbl_md_customermeterdetails where cmd_cust_id_ref="
						+ str_CustID + " and cmd_setno=" + d(t, "SETNO") + " and cmd_metercategory=" + str_MeterType + " and cmd_meterstatus>=0");
				int int_F_ID = pbl_cls_DBChecks
						.pbl_stc_str_getIntFromSelectQuery("select cmd_f_id_ref from tbl_md_customermeterdetails where cmd_meter_id=" + int_CMD_Meter_ID);
				int int_prv_MStatus = pbl_cls_DBChecks
						.pbl_stc_str_getIntFromSelectQuery("select cmd_meterstatus from tbl_md_CustomerMeterDetails where cmd_meter_id=" + int_CMD_Meter_ID);
				int int_MStatus = intOf(d(t, "METERSTATUS")), int_FinalMR = intOf(d(t, "FINALMR")), int_PrevMR = intOf(d(t, "PREVIOUSMR"));
				int int_MRange = intOf(d(t, "METERRANGE")), int_UA = intOf(d(t, "UNITSADVANCED")), int_MF = intOf(d(t, "MULTIPLYFACTOR"));
				int int_CID = intOf(str_CustID), int_SetNo = intOf(d(t, "SETNO")), int_ResetNo = intOf(d(t, "RESETNO"));
				MDI_MRChecks obj_MRC;
				if (str_MDI_MR_MeterType == null)
					obj_MRC = new MDI_MRChecks(int_prv_MStatus, int_MStatus, int_FinalMR, int_PrevMR, int_MRange, int_UA, int_MF, int_TrfCode,
							int_CID, str_MDI_MR_MeterType, 0, int_SetNo, int_DocID);
				else
					// kept as in Compiere: this call binds to the same (..., corrMonthUnits, setno, DOCID) constructor, so the reset no is
					// passed as corrected month units, 0 as set no and the set no as document id
					obj_MRC = new MDI_MRChecks(int_prv_MStatus, int_MStatus, int_FinalMR, int_PrevMR, int_MRange, int_UA, int_MF, int_TrfCode,
							int_CID, str_MDI_MR_MeterType, int_ResetNo, 0, int_SetNo);
				cls_OutCome obj_OC = obj_MRC.pbl_cls_OC_performMRChecks();
				int_Total_UnitsToBeBilled += obj_OC.pbl_int_getUnitsToBeBilled();
				errors(obj_OC, int_UMRMD_ID, al_Errors_Quries);
				al_CMD_Quries.add("Insert into TBL_MRMeterDetail (" + "UMRMD_ID," + "UMRMD_UMRD_ID_REF," + "UMRMD_CMD_METER_ID_REF,"
						+ "UMRMD_SETNO," + "UMRMD_METERCATEGORY," + "UMRMD_PRESENTREADING," + "UMRMD_PREVIOUSREADING," + "UMRMD_METERSTATUS,"
						+ str_ResetNo_Col + "UMRMD_UNITSADVANCED," + "UMRMD_MULTIPLYINGFACTOR," + "UMRMD_F_ID_REF," + "UMRMD_UNITSTOBEBILLED) VALUES ("
						+ int_UMRMD_ID + "," + int_UMRD_ID + "," + int_CMD_Meter_ID + "," + d(t, "SETNO") + "," + str_MeterType + ","
						+ d(t, "FINALMR") + "," + d(t, "PREVIOUSMR") + "," + d(t, "METERSTATUS") + "," + str_ResetNo_Value + d(t, "UNITSADVANCED")
						+ "," + d(t, "MULTIPLYFACTOR") + "," + int_F_ID + "," + d(t, "UNITSADVANCED") + ")");
			}
		}
		if (bln_MeterRemoved)
			al_CMD_Quries.add("Insert into TBL_MRDetail (" + "UMRD_ID," + "UMRD_DOC_ID_REF," + "UMRD_CUST_ID_REF," + "UMRD_CONSUMERNO,"
					+ "UMRD_TOTALNOOFSETS," + "UMRD_UNITSTOBEBILLED," + "UMRD_REMARKS," + "UMRD_TRF_ID_REF," + "UMRD_LOAD," + "UMRD_CUSTOMERSTATUS,"
					+ "UMRD_VERSION ) VALUES (" + int_UMRD_ID + "," + int_DocID + "," + str_CustID + "," + int_CNo + "," + int_MD_TotalSets + ","
					+ int_Total_UnitsToBeBilled + "," + "''," + q(ci("TARIFF")) + "," + q(ci("LOAD")) + "," + q(md("cust_status")) + ","
					+ int_Version + ")");
	}

	private static void errors(cls_OutCome obj_OC, long umrmdId, List<String> al_Errors_Quries) {
		int[] Errors = obj_OC.pbl_int_getError();
		for (int i = 0; i < Errors.length; i++) {
			if (Errors[i] != 0)
				al_Errors_Quries.add("insert into tbl_mrerrors(UMRE_ERR_ID_REF,UMRE_UMRMD_ID_REF)values(" + Errors[i] + "," + umrmdId + ")");
		}
	}

	/**
	 * Installed meters (mu_generalmeters_save / mu_industrialmeters_save) -> TBL_METERDETAILS by the NEW connection type. Meter type id:
	 * MT_VIEW_ID -> MT_METERCODE (AVU_METERCODE_LIST) -> MT_ID of manufacturer / range / MF. false = Compiere's "return false" when the
	 * MT_ID query fails in SQL.
	 */
	private boolean installedMeters(String str_CustID, int int_DocID, int int_Version, List<String> al_CMD_I_Quries) {
		String str_ConnType = ci("CONNECTIONTYPE");
		int int_ConnType = 0;
		if (null != str_ConnType)
			int_ConnType = Integer.parseInt(str_ConnType);
		if (1 == int_ConnType) {
			String t = "mu_generalmeters_save";
			while (super.pbl_bln_isNextRowAvailable(t)) {
				String str_METERCODE = "";
				String METERCODE = meterCode(d(t, "METERCODE"));
				String query_mc = "SELECT mt_id FROM tbl_md_metertypes" + " inner join tbl_md_metertypedetails on MTD_MT_ID_REF = MT_ID"
						+ " WHERE MT_METERCODE = " + text(METERCODE) + " AND MT_MANUF_ID_REF = " + text(d(t, "MANUFACTURER"))
						+ " AND MT_METERRANGE = " + text(d(t, "METERRANGE")) + " AND MTD_MULTIPLYINGFACTORVALUE = " + text(d(t, "MULTIPLYFACTOR"));
				try {
					Map<String, Object> r = firstRow(query_mc);
					if (r != null)
						str_METERCODE = str(r.get("MT_ID"));
				} catch (SQLException e) {
					log.log(Level.WARNING, query_mc, e);
					return false;
				}
				al_CMD_I_Quries.add("insert into tbl_meterdetails (" + "UCMD_DOC_ID_REF," + "UCMD_CMD_ID_REF," + "UCMD_CUST_ID_REF," + "UCMD_SETNO,"
						+ "UCMD_METERCATEGORY," + "UCMD_F_ID_REF," + "UCMD_DT_ID_REF," + "UCMD_METERNUMBER," + "UCMD_ML_ID_REF,"
						+ "UCMD_MANUF_ID_REF," + "UCMD_MT_ID_REF," + "UCMD_MULTIPLYINGFACTOR," + "UCMD_METERRANGE," + "UCMD_PRESENTREADING,"
						+ "UCMD_ISCOMBO," + "UCMD_KVARHCODE," + "UCMD_RESETNO," + "UCMD_METERSTATUS," + "UCMD_VERSION) values(" + int_DocID + ","
						+ "0," + str_CustID + "," + d(t, "METER_SEQ_NO") + "," + "1," + d(t, "FEEDER") + "," + d(t, "DISTRIBUTIONTRANSFORMER") + ","
						+ d(t, "METERNUMBER") + "," + d(t, "LOCATION") + "," + d(t, "MANUFACTURER") + "," + str_METERCODE + ","
						+ d(t, "MULTIPLYFACTOR") + "," + d(t, "METERRANGE") + "," + d(t, "INITIALMR") + "," + "0," + "0," + "0," + "0," + int_Version
						+ ")");
			}
		} else if (2 == int_ConnType || (3 == int_ConnType)) {
			String t = "mu_industrialmeters_save";
			while (super.pbl_bln_isNextRowAvailable(t)) {
				String str_MeterType = d(t, "METERTYPE");
				String str_F_ID;
				if (str_MeterType != null && (str_MeterType.equals("2") || str_MeterType.equals("3"))) {
					// KVARH / MDI meter: feeder of the KWH meter (type 1) of the same set
					str_F_ID = "" + pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("select FEEDER from mu_industrialmeters where CU_NAMECONTACTS_DETAIL_ID="
							+ text(d(t, "CU_NAMECONTACTS_DETAIL_ID")) + " and SETNO=" + text(d(t, "SETNO")) + " and METERTYPE='1'");
				} else {
					str_F_ID = d(t, "FEEDER");
				}
				String str_IsCombo = d(t, "ISCOMBO");
				String str_KVARH_CODE = d(t, "KVARH_CODE");
				String str_ResetNo = d(t, "RESETNO");
				String str_MRange = d(t, "METERRANGE");
				String str_METERCODE = "";
				String METERCODE = meterCode(d(t, "METERCODE"));
				if (METERCODE != null && str_MeterType.equals("3")) {
					// MDI meter: code / range of the KWH meter of the set; the MT_ID query below uses the MDI view code (kept as in Compiere)
					String str_MeterQuery = "select METERCODE,METERRANGE from mu_industrialmeters where CU_NAMECONTACTS_DETAIL_ID="
							+ text(d(t, "CU_NAMECONTACTS_DETAIL_ID")) + " and SETNO=" + text(d(t, "SETNO")) + " and METERTYPE='1'";
					try {
						Map<String, Object> r = firstRow(str_MeterQuery);
						if (r != null) {
							str_METERCODE = str(r.get("METERCODE"));
							str_MRange = str(r.get("METERRANGE"));
						}
						String query_mc = "SELECT mt_id FROM tbl_md_metertypes" + " inner join tbl_md_metertypedetails on MTD_MT_ID_REF = MT_ID"
								+ " WHERE MT_METERCODE = " + text(METERCODE) + " AND MT_MANUF_ID_REF = " + text(d(t, "MANUFACTURER"))
								+ " AND MT_METERRANGE = " + text(str_MRange) + " AND MTD_MULTIPLYINGFACTORVALUE = " + text(d(t, "MULTIPLYFACTOR"));
						r = firstRow(query_mc);
						if (r != null)
							str_METERCODE = str(r.get("MT_ID"));
					} catch (SQLException e) {
						log.log(Level.WARNING, str_MeterQuery, e); // Compiere: only printed
					}
				} else {
					String query_mc = "SELECT mt_id FROM tbl_md_metertypes" + " inner join tbl_md_metertypedetails on MTD_MT_ID_REF = MT_ID"
							+ " WHERE MT_METERCODE = " + text(METERCODE) + " AND MT_MANUF_ID_REF = " + text(d(t, "MANUFACTURER"))
							+ " AND MT_METERRANGE = " + text(d(t, "METERRANGE")) + " AND MTD_MULTIPLYINGFACTORVALUE = " + text(d(t, "MULTIPLYFACTOR"));
					try {
						Map<String, Object> r = firstRow(query_mc);
						if (r != null)
							str_METERCODE = str(r.get("MT_ID"));
					} catch (SQLException e) {
						log.log(Level.WARNING, query_mc, e);
						return false;
					}
				}
				int int_IsCombo = 0;
				if (null != str_IsCombo && str_IsCombo.equals("Y"))
					int_IsCombo = 1;
				if (null == str_KVARH_CODE || str_KVARH_CODE.trim().equals(""))
					str_KVARH_CODE = "0";
				if (null == str_ResetNo || str_ResetNo.trim().equals(""))
					str_ResetNo = "0";
				if (null == str_MRange || str_MRange.trim().equals(""))
					str_MRange = "0";
				al_CMD_I_Quries.add("insert into tbl_meterdetails (" + "UCMD_DOC_ID_REF," + "UCMD_CMD_ID_REF," + "UCMD_CUST_ID_REF," + "UCMD_SETNO,"
						+ "UCMD_METERCATEGORY," + "UCMD_F_ID_REF," + "UCMD_DT_ID_REF," + "UCMD_METERNUMBER," + "UCMD_ML_ID_REF,"
						+ "UCMD_MANUF_ID_REF," + "UCMD_MT_ID_REF," + "UCMD_MULTIPLYINGFACTOR," + "UCMD_METERRANGE," + "UCMD_PRESENTREADING,"
						+ "UCMD_ISCOMBO," + "UCMD_KVARHCODE," + "UCMD_RESETNO," + "UCMD_METERSTATUS," + "UCMD_VERSION) values(" + int_DocID + ","
						+ "0," + str_CustID + "," + d(t, "SETNO") + "," + str_MeterType + "," + str_F_ID + "," + d(t, "DISTRIBUTIONTRANSFORMER") + ","
						+ d(t, "METERNO") + "," + d(t, "LOCATION") + "," + d(t, "MANUFACTURER") + "," + str_METERCODE + "," + d(t, "MULTIPLYFACTOR")
						+ "," + str_MRange + "," + d(t, "INITIALMR") + "," + int_IsCombo + "," + str_KVARH_CODE + "," + str_ResetNo + "," + "0,"
						+ int_Version + ")");
			}
		}
		return true;
	}

	/** MT_METERCODE of the meter code list view (Compiere: "" when no row, an SQL error is only printed) */
	private static String meterCode(String viewId) {
		String sql = "select MT_METERCODE from AVU_METERCODE_LIST where MT_VIEW_ID=" + viewId + "";
		try {
			Map<String, Object> r = firstRow(sql);
			return r == null ? "" : str(r.get("MT_METERCODE"));
		} catch (SQLException e) {
			log.log(Level.WARNING, sql, e);
			return "";
		}
	}

	// ---------------------------------------------------------------- delete the window rows

	/** was pbl_bln_DelFromTariffLoad (after Submit / Approve / Reject / Allow Edit) */
	public boolean pbl_bln_DelFromTariffLoad(int p_int_Record_id) {
		String[] tables = { "cu_namecontacts_detail", "cu_namecontacts_meters", "cu_namecontacts_history", "cu_connectioninfo",
				"cu_tariff_othercharges", "cu_tariff_othercharges_detail", "cu_capitalcost", "cu_tariff_meterchanged", "mu_generalmeters_r",
				"mu_industrialmeters_r", "mu_generalmeters", "mu_industrialmeters", "cu_tariff_noofmeters", "cu_tariff_category",
				"cu_tariff_streetlight", "cu_namecontacts_approval", "cu_tariff_buttons", "cu_trf_bg" };
		boolean bln_IsDeleted = true;
		for (String t : tables) {
			if (bln_IsDeleted)
				bln_IsDeleted = super.pbl_bln_AddToTransaction("delete from " + t + " where cu_namecontacts_detail_id=" + p_int_Record_id);
		}
		return bln_IsDeleted;
	}

	// ---------------------------------------------------------------- helpers

	/** was pvt_NullToZero */
	public static String pvt_NullToZero(String p_str_Val) {
		if (null == p_str_Val || p_str_Val.trim().equals(""))
			return "0";
		return p_str_Val;
	}

	/** was pvt_MakeQueryValue: null / blank -&gt; null, else quoted (iDempiere: ' doubled) */
	public static String q(String v) {
		return pbl_cls_NameContactsDocument.q(v);
	}

	/** Compiere's '" + value + "' (always quoted, null -&gt; 'null'), ' doubled */
	private static String text(String v) {
		return "'" + String.valueOf(v).replace("'", "''") + "'";
	}

	private static int intOf(String v) {
		try {
			return Integer.parseInt(v);
		} catch (Exception e) {
			return 0; // Compiere: parse error printed, value stays 0
		}
	}

	/** was pbl_cls_DBChecks.pbl_stc_str_getLongFromSelectQuery: 0 when no row / error */
	private static long getLong(String sql) {
		pbl_cls_Document doc = new pbl_cls_Document();
		doc.prt_vid_setQuery(sql);
		try {
			return Long.parseLong(doc.pbl_bln_executeQuery_str(1));
		} catch (Exception e) {
			return 0;
		}
	}

	/** was pbl_cls_DBChecks.getDescription: first column as typed text, "" when no row / error */
	private static String getDescription(String sql) {
		pbl_cls_Document doc = new pbl_cls_Document();
		doc.prt_vid_setQuery(sql);
		try {
			return doc.pbl_bln_executeQuery(1);
		} catch (Exception e) {
			return "";
		}
	}

	/** first row (COLUMN upper case -&gt; value), null when there is no row; an SQL error is thrown (Compiere: caught by the caller) */
	private static Map<String, Object> firstRow(String sql) throws SQLException {
		PreparedStatement ps = null;
		ResultSet rs = null;
		try {
			ps = DB.prepareStatement(sql, null);
			rs = ps.executeQuery();
			if (!rs.next())
				return null;
			Map<String, Object> row = new HashMap<>();
			int n = rs.getMetaData().getColumnCount();
			for (int i = 1; i <= n; i++)
				row.put(rs.getMetaData().getColumnName(i).toUpperCase(), rs.getObject(i));
			return row;
		} finally {
			DB.close(rs, ps);
		}
	}

	/** rs.getString of a value read by firstRow (numbers without ".0") */
	private static String str(Object o) {
		if (o == null)
			return null;
		if (o instanceof BigDecimal)
			return ((BigDecimal) o).toPlainString();
		return o.toString();
	}
}
