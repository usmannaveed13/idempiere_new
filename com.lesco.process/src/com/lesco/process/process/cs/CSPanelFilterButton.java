package com.lesco.process.process.cs;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.HashMap;
import java.util.List;
import java.util.logging.Level;

import org.adempiere.exceptions.AdempiereException;
import org.compiere.process.SvrProcess;
import org.compiere.util.DB;
import org.compiere.util.Env;

import com.lesco.process.util.BillInstalment;
import com.lesco.process.util.BillInstalmentWindow;
import com.lesco.process.util.ChangeMdiHistory;
import com.lesco.process.util.CsFilter;
import com.lesco.process.util.CsSequence;
import com.lesco.process.util.DueDateExtension;
import com.lesco.process.util.PblDocument;
import com.lesco.process.util.PtvFeeAdjustment;
import com.lesco.process.util.ProcessWindowRefresh;
import com.lesco.process.util.WapdaEmpFreeSupply;
import com.lesco.process.util.WithdrawInstalment;
import com.lesco.process.util.WithdrawLps;

/**
 * Port of Compiere <code>org.compiere.cs.pbl_cls_CSPanelFilterButton</code> (Customer Services Panel,
 * tab "CS Filter"). One class serves many buttons, selected by AD_Process_ID. Ported so far:
 * <ul>
 * <li>1000335 Details: fills Customer Details, Meter Info and CS Filter Button tabs of the panel</li>
 * <li>1000860 Reset: clears the panel and its helper tables</li>
 * <li>1000366 Bill Installments (step 1): checks, fills the helper rows and opens AD window 1000409</li>
 * <li>1000354 Withdraw Installments: same for AD window 1000414</li>
 * <li>1000343 Due Date Extension: same for AD window 1000127</li>
 * <li>1000356 Adjust PTV Fee: same for AD window 1000385</li>
 * <li>1000358 WE Free Supply: same for AD window 1000422</li>
 * <li>1002703 Change MDI History: same for AD window 1001173; 1000360 Withdraw LPS: same for AD window 1000403</li>
 * <li>1000508 View Details of window 1000420 "Finalized Customer Service Transactions" (Bill Instalment, Withdrawal, DDE, PTV Fee, WEFS)</li>
 * </ul>
 * Any other AD_Process_ID using this class gets a message and nothing is changed.
 * <p>
 * Compiere and iDempiere share the same database: no table or Application Dictionary change is needed.
 */
public class CSPanelFilterButton extends SvrProcess {

	public static final int PROCESS_DETAILS = 1000335;
	public static final int PROCESS_RESET = 1000860;
	public static final int PROCESS_BILL_INSTALMENT = BillInstalment.PROCESS_ID;
	/** window 1000420 "Finalized Customer Service Transactions", button View Details */
	public static final int PROCESS_FINALIZED_VIEW_DETAIL = 1000508;

	/** returned for buttons that still run only in Compiere */
	public static final String NOT_PORTED = "This button is not yet ported to iDempiere";

	private static final String[] MONTHS = { "Jan ", "Feb ", "Mar ", "Apr ", "May ", "Jun ", "Jul ", "Aug ", "Sep ",
			"Oct ", "Nov ", "Dec " };

	private final CsFilter csFilter = new CsFilter();
	private int custId = 0;
	private int orgId = 0;

	@Override
	protected void prepare() {
	}

	/** was RunProcess + doIt: dispatch on AD_Process_ID */
	@Override
	protected String doIt() throws Exception {
		int pid = getProcessInfo().getAD_Process_ID();
		int recID = getRecord_ID();
		int clientId = getAD_Client_ID();
		int userId = getAD_User_ID();
		orgId = Env.getAD_Org_ID(getCtx());
		csFilter.setConstants(clientId, orgId, userId);
		if (log.isLoggable(Level.INFO))
			log.info("pid=" + pid + " CS_PanelFilter_ID=" + recID + " client=" + clientId + " org=" + orgId + " user=" + userId);

		if (pid == PROCESS_DETAILS)
			return details(recID);
		if (pid == PROCESS_RESET)
			return reset(recID);
		if (pid == PROCESS_BILL_INSTALMENT)
			return billInstalment(recID, userId);
		if (pid == WithdrawInstalment.PROCESS_ID)
			return withdrawInstalment(recID);
		if (pid == DueDateExtension.PROCESS_ID)
			return dueDateExtension(recID, userId);
		if (pid == PROCESS_FINALIZED_VIEW_DETAIL)
			return finalizedViewDetail(recID, userId);
		if (pid == PtvFeeAdjustment.PROCESS_ID)
			return ptvFeeAdjustment(recID);
		if (pid == WapdaEmpFreeSupply.PROCESS_ID)
			return weFreeSupply(recID);
		if (pid == ChangeMdiHistory.PROCESS_ID)
			return changeMdiHistory(recID);
		if (pid == WithdrawLps.PROCESS_ID)
			return withdrawLps(recID);
		return NOT_PORTED;
	}

	// ---------------------------------------------------------------- Details

	/** was RunProcess, branch pid == 1000335 */
	private String details(int recID) {
		boolean ok = customerDetails(recID, 0, "Cs_CustomerDetails", true);
		if (!ok) {
			resetPanel(recID);
			refreshTabs();
			throw new AdempiereException("Invalid Customer ID or Reference No.");
		}
		if (!setMeterDetail(recID, "CS_MeterInfo"))
			throw new AdempiereException("Could not load the meter details");
		if (!panelButton(recID, "CS_PANELFILTERBUTTON"))
			throw new AdempiereException("Could not load the panel buttons");
		refreshTabs();
		return "";
	}

	/** was pvt_bln_CustomerDetails: resolve the customer from CustomerID / ReferenceNo and fill the table */
	private boolean customerDetails(int recID, int pCustId, String table, boolean withCdId) {
		PblDocument doc = new PblDocument();
		List<Object> params = new ArrayList<>();
		params.add(recID);
		doc.setQuery("delete from " + table + " where CS_PanelFilter_ID = ? ");
		doc.executeQuery(params);

		String col1;
		String col2 = "";
		String ouWhere = "";
		if (pCustId == 0) {
			String ou = "CASE WHEN " + orgId + " BETWEEN 90001 AND 900012 "
					+ " THEN (SELECT OU_CODE FROM TBL_MD_OPERATIONUNITS "
					+ " WHERE OU_ID = (SELECT OU_PARENT_REF FROM TBL_MD_OPERATIONOFFICES WHERE OU_CODE = " + orgId + ")) ELSE "
					+ orgId + " END ";
			// the user may only see customers of operation units under his office
			ouWhere = " and ( cust_ou_id_ref in \n" + " (SELECT ou_id FROM tbl_md_operationunits ou \n "
					+ " WHERE ''||ou_code like \n"
					+ " (SELECT REPLACE(''||ou_code,'0','_') FROM tbl_md_operationunits WHERE ou_code= " + ou + " )  ) "
					+ " OR (cust_ou_id_ref in    " + " (SELECT ou_id FROM tbl_md_operationunits ou  \n "
					+ " WHERE ou_code in  " + " ( SELECT ou_code FROM tbl_md_operationunits,TBL_MD_OU_SUBSET \n"
					+ " WHERE ou_code like REPLACE(OUS_SUBSET,'0','_')  \n "
					+ " AND OUS_OU_ID_REF = (Select ou_id FROM tbl_md_operationunits WHERE ou_code =  " + ou + " )) ) )) ";

			params = new ArrayList<>();
			params.add(recID);
			doc.setQuery("select customerid,referenceno from Cs_PanelFilter where cs_panelfilter_id = ? ");
			col1 = doc.executeQuery(1, params);
			col2 = doc.executeQuery(2, params);
		} else {
			col1 = "" + pCustId;
		}

		StringBuilder where = new StringBuilder(" where ");
		boolean isFirst = true;
		boolean applyFilter = false;
		params = new ArrayList<>();
		if (col1 != null && !col1.trim().equals("")) {
			where.append("CUST_ID = ? ");
			params.add(col1);
			isFirst = false;
			applyFilter = true;
		}
		// Reference No: batch-subdivision-consumer
		if (col2 != null && !col2.trim().equals("") && !col2.trim().equals("--")) {
			String[] r = col2.split("-");
			if (r.length < 3)
				return false;
			int bid;
			int ouid;
			int cno;
			try {
				bid = Integer.parseInt(r[0].equals("") ? "0" : r[0]);
				ouid = Integer.parseInt(r[1].equals("") ? "0" : r[1]);
				cno = Integer.parseInt(r[2].equals("") ? "0" : r[2]);
			} catch (NumberFormatException e) {
				return false;
			}
			where.append(isFirst ? "" : " and ")
					.append(" cust_b_id_ref = ? AND \n cust_ou_id_ref = ? AND \n cust_consumerno = ? \n");
			params.add(bid);
			params.add(ouid);
			params.add(cno);
			applyFilter = true;
		}
		where.append(ouWhere);
		if (applyFilter) {
			doc.setQuery("select CUST_ID  from tbl_md_customers " + where);
			col1 = doc.executeQuery(1, params);
			if (col1 == null || col1.equals(""))
				return false;
			if (!loadCustomerDetail(Integer.parseInt(col1)))
				return false;
			// add the panel key to the insert fragment
			String fragment = csFilter.colVal.get(0);
			String colName = fragment.substring(fragment.indexOf("(") + 1, fragment.indexOf(")"));
			String colValue = fragment.substring(fragment.indexOf("(", fragment.indexOf(")")) + 1, fragment.lastIndexOf(")"));
			colName += ",CS_PANELFILTER_ID,CS_CD_ID";
			colValue += "," + recID + "," + recID;
			csFilter.colVal.clear();
			csFilter.colVal.addElement("(" + colName + ") values(" + colValue + ")");
		}
		csFilter.executePopulateQuery(table, "CS_PANELFILTER_ID", "" + recID);
		return true;
	}

	/**
	 * was prt_hmp_getCustomerDetail: build the insert fragment for the customer into csFilter.colVal.
	 * @return false when the customer was not found
	 */
	private boolean loadCustomerDetail(int pCustId) {
		PblDocument doc = new PblDocument();
		doc.setQuery("SELECT NVL(TO_CHAR(CA_CURRENTDUEDATE,'YYYYMMDD'),0)  , TO_CHAR(SYSDATE,'YYYYMMDD')   "
				+ " FROM LESCOPROD.TBL_MD_CUSTOMERACCOUNT WHERE CA_CUST_ID_rEF = " + pCustId + "   ");
		int dueDate = parseInt(doc.executeQuery(1));
		int sysdate = parseInt(doc.executeQuery(2));

		custId = pCustId;
		String query = "Select LPAD(b.B_No,2,'0')||'-'||o.ou_Code||'-'||LPAD(cust_consumerNo,7,'0') REF_NO,"
				+ " NVL(CUST_OLD_REFNO,' ') OLD_REF_NO,Cust_Id CUSTOMER_NO,"
				+ " To_Char(cust_dateofconnection,'dd-Mon-YYYY') CONNECTION_DATE," + " cust_name Name,"
				+ " trim(cust_address1)||' '||trim(cust_address2) ADDRESS," + " Cust_NIC NIC,"
				+ " NVL(Cust_GST,' ') GST," + " NVL(cust_NTN,' ') NTN," + "NVL(cust_occupant_cnic,0) occupant_cnic , "
				+ " Trf_Abbreviation TARIFF," + " cust_load LOAD,"
				+ " NVL(cust_TotalSecurity,0) SECURITY_AMOUNT , NVL(cust_totalbankguarantee,0) BANK_GURANTEE ,"
				+ " cust_ElectricityDuty ELECTRICITY_DUTY," + " NVL(SCC_CODE||'-'||scc_Description,' ') Classification,"
				+ " Cust_SeasonalCode SEASON_STATUS," + " cust_NoofAcs NO_OF_ACS," + " cust_noofTvSets NO_OF_TVS,"
				+ " case when cust_ruralUrban =1 then 'U' else 'R' end RURAL_URBAN,"
				+ " NVL((Select GDC_Name FROM tbl_md_GovtDeptCodes WHERE cust_Gdc_Id_Ref = GDC_id),' ') GOVT_DEPARTMENT, "
				+ " Cust_IncomeTaxCode IT_EXEMPTION, " + " NVL(CUST_STATUS,'0') PRESENT_OCCUPANT," + " "
				+ getUnits(pCustId) + " UNIT_BILLED " + " FROM "
				+ " Tbl_MD_Customers inner join tbl_md_StandardClassCodes on cust_scc_id_ref = scc_id and Cust_id = "
				+ pCustId + " inner join tbl_md_tariffs t on cust_trf_id_ref = trf_id "
				+ " inner join tbl_md_Batches b on cust_b_id_ref = b_id "
				+ " inner join tbl_md_OperationUnits o on cust_ou_id_ref = ou_id " + " where Cust_id = " + pCustId;

		HashMap<String, String> data = csFilter.executeSelectQuery(query);
		if (data == null || csFilter.colVal.isEmpty())
			return false;
		String fragment = csFilter.colVal.get(0);
		StringBuilder colName = new StringBuilder(fragment.substring(fragment.indexOf("(") + 1, fragment.indexOf(")")));
		StringBuilder colValue = new StringBuilder(
				fragment.substring(fragment.indexOf("(", fragment.indexOf(")")) + 1, fragment.lastIndexOf(")")));

		Statement stm = null;
		ResultSet rs = null;
		try {
			stm = DB.createStatement();
			// number of meter sets
			String connType = "2";
			int meters = 0;
			rs = stm.executeQuery("Select Cust_connectionType from tbl_md_customers where cust_id = " + pCustId);
			if (rs.next())
				connType = rs.getString(1);
			rs.close();
			rs = stm.executeQuery("Select count(*) from tbl_md_customerMeterDetails where  CMD_METERSTATUS>-1 and cmd_cust_id_ref = "
					+ pCustId);
			if (rs.next())
				meters = rs.getInt(1);
			rs.close();
			if (!"1".equals(connType))
				meters = meters / 3;
			colName.append(",NO_OF_MTR_SET");
			colValue.append(",").append(meters);

			// last payment, billing month, due date, balances
			rs = stm.executeQuery("Select ca_LastpaymentAmount||' on '|| CA_LastPaymentDate||' at '||( SELECT BB_Name FROM tbl_md_banksbranches WHERE bb_id = ca_lastpaymentbb_id_ref  ) payment ,"
					+ "Billcyc_Month," + "NVL(ca_CurrentDueDate,SYSDATE),"
					+ "Ca_TotalDeferredAmount,ca_Unpaiddebt,ca_TotalAccountBalance from tbl_md_customerAccount "
					+ " inner join tbl_md_billingcycles on ca_billcyc_id_ref = billcyc_id " + " AND ca_cust_id_ref = "
					+ pCustId + "");
			if (rs.next()) {
				String s = rs.getString(1);
				colName.append(",LAST_BILL_PAID");
				colValue.append(",").append(quote(s));
				Calendar cal = new GregorianCalendar();
				cal.setTime(rs.getDate(2));
				s = month(cal.get(Calendar.MONTH) + 1) + "-" + cal.get(Calendar.YEAR);
				colName.append(",BILLING_MONTH");
				colValue.append(",").append(quote(s));
				s = rs.getDate(3).toString();
				colName.append(",DUE_DATE ");
				colValue.append(",To_Char(TO_DATE('").append(s).append("','yyyy,mm,dd'),'dd-Mon-YYYY') ");
				colName.append(",DISPUTED_AMNT ");
				colValue.append(",").append(rs.getInt(4)).append(" ");
				colName.append(",UNPAID_DEBT ");
				colValue.append(",").append(rs.getInt(5)).append(" ");
				colName.append(",BILL_AMOUNT ");
				colValue.append(",").append(rs.getInt(6)).append(" ");
			}
			rs.close();

			// remaining instalments
			rs = stm.executeQuery("Select NVL(CI_REMAININGINSTALLMENTS,0) from tbl_md_customerInstallments where ci_InstallmentType = 11 and CI_Cust_Id_Ref = "
					+ pCustId);
			if (rs.next()) {
				colName.append(",INSTALMENT ");
				colValue.append(",").append(rs.getInt(1)).append(" ");
			}
			rs.close();

			// meter reading date
			rs = stm.executeQuery("SELECT To_Char(UBSD_MRFINALDATE,'dd-Mon-YYYY') FROM TBL_BILLINGSCHEDULEDETAIL inner join tbl_doc_index on doc_id = ubsd_doc_id_ref AND doc_docs_id_ref = 37 AND DOC_CURRENTVERSION = UBSD_VERSION  AND ubsd_b_id_ref  =(select cust_b_id_ref FROM tbl_md_customers WHERE cust_id = "
					+ pCustId + ") AND doc_billcyc_id_ref = (select ca_billcyc_id_ref FROM tbl_md_customeraccount WHERE ca_cust_id_ref = "
					+ pCustId + ")");
			if (rs.next()) {
				colName.append(",READING_DATE ");
				colValue.append(",").append(quote(rs.getString(1)));
			}
			rs.close();

			// arrears: after the due date only the arrears types, otherwise all unpaid types
			String arrear;
			if (sysdate > dueDate)
				arrear = " SELECT NVL((SELECT ROUND(Sum(CBC_BILLINGCOMPONENTAMOUNT)) \n "
						+ "  FROM tbl_md_customerBillcomponents \n "
						+ "  INNER JOIN TBL_MD_BILLINGCOMPONENTS ON BC_ID = CBC_BC_ID_REF AND BC_ISSUBSIDY = 0 \n "
						+ "  WHERE \n " + "  CBC_TYPE  in ( 2,32,35,36) AND \n " + " 	CBC_CUST_ID_REF = " + pCustId
						+ "),0    ) Arrears FROM dual \n ";
			else
				arrear = " SELECT NVL((SELECT ROUND(Sum(CBC_BILLINGCOMPONENTAMOUNT)) \n "
						+ "  FROM tbl_md_customerBillcomponents \n "
						+ "  INNER JOIN TBL_MD_BILLINGCOMPONENTS ON BC_ID = CBC_BC_ID_REF AND BC_ISSUBSIDY = 0 \n "
						+ "  WHERE  CBC_TYPE  in ( 1,2,11,31,32,33,34,35,36) AND \n " + " 	CBC_CUST_ID_REF = " + pCustId
						+ "),0    ) Arrears FROM dual \n ";
			int arr = 0;
			int arrAge = 0;
			rs = stm.executeQuery(arrear);
			if (rs.next())
				arr = rs.getInt(1);
			rs.close();
			rs = stm.executeQuery("SELECT Max(CDI_UNPAIDAGE) FROM TBL_MD_CUSTOMERDEFAULTINFO WHERE CDI_CUST_ID_REF = "
					+ pCustId + "");
			if (rs.next())
				arrAge = rs.getInt(1);
			rs.close();
			String arrearsAge = arr > 0 ? arr + "/" + arrAge : "";
			colName.append(",AREAS_AGE ");
			colValue.append(",").append(quote(arrearsAge)).append(" ");
		} catch (SQLException e) {
			log.log(Level.SEVERE, "Customer detail " + pCustId, e);
			return false;
		} finally {
			DB.close(rs, stm);
		}
		csFilter.colVal.clear();
		csFilter.colVal.addElement("(" + colName + ") values(" + colValue + ")");
		return true;
	}

	/** was pbl_bln_setMeterDetail */
	private boolean setMeterDetail(int recID, String table) {
		try {
			execute("Delete from " + table + " where CS_PanelFilter_ID = " + recID);
			String query = "Select " + recID + " CS_METERINFO_ID,CMD_METER_ID CS_METER_ID_REF,cmd_SETNO || cmd_metercategory CS_MID_ID,"
					+ " cmd_meternumber METERNUMBER,NVL(ml_code,' ') LOCATION," + " cmd_multiplyingFactor MULTIPLYFACTOR,"
					+ " CMD_PREVIOUSREADING PREVIOUS_READING,case when cmd_metercategory = 1 then 'KWH' else case when cmd_metercategory = 2 then 'KVARH' else 'MDI' END END METER_TYPE,"
					+ " cmd_presentreading PRESENT_READING, case when cmd_MeterStatus in (4,7) then LPAD('9',CMD_METERRANGE,'9') + 1 - CMD_PREVIOUSREADING + cmd_presentreading else (cmd_presentreading - CMD_PREVIOUSREADING) * cmd_multiplyingFactor END UNITS,cmd_MeterStatus METER_STATUS,"
					+ recID + " CS_PANELFILTER_ID " + " from tbl_md_customermeterdetails "
					+ " left outer join tbl_md_meterlocations on cmd_ml_id_ref = ml_id "
					+ " left outer join tbl_md_feeders on cmd_f_id_ref = f_id "
					+ " left outer join tbl_md_manufacturers on cmd_manuf_id_ref = manuf_id "
					+ " left outer join tbl_md_meterTypes on cmd_mt_id_ref = mt_id "
					+ " WHERE CMD_METERSTATUS>-1 and CMD_cust_id_ref = " + custId;
			csFilter.executeSelectQuery(query);
			csFilter.executePopulateQuery(table, "CS_PANELFILTER_ID", "" + recID);
		} catch (SQLException e) {
			log.log(Level.SEVERE, "Meter detail", e);
			return false;
		}
		return true;
	}

	/** was pbl_bln_CSPanelButton: one row in CS_PANELFILTERBUTTON enabling the buttons for this customer */
	private boolean panelButton(int recID, String table) {
		try {
			execute("delete from " + table + " where CS_PanelFilter_ID is null or CS_PanelFilter_ID = " + recID);
			PblDocument doc = new PblDocument();
			doc.setQuery("Select cust_status,cust_b_id_ref FROM tbl_md_customers WHERE cust_id = " + custId);
			String status = doc.executeQuery(1);
			String batch = doc.executeQuery(2);
			status = status == null ? "" : status;
			if (batch == null || batch.equals(""))
				batch = "0";
			String nvlStatus = "NVL(" + (status.equals("") ? "null" : status) + ",-2)";
			String q = "INSERT INTO  " + table + " ("
					+ "AD_ORG_ID,AD_CLIENT_ID,CREATED,UPDATED,CREATEDBY,UPDATEDBY,ISACTIVE,"
					+ "DUE_DATE_EXTENTION,PAID_BILL_CORRECTION,WRONG_READING,SEGREGATION,"
					+ "BILL_INSTALMENTS,WITHDRAW_INSTALMENTS,ADJUST_PTV_FEE,WE_FREE_SUPPLY,WITHDRAW_LPS,"
					+ "DUPLICATE_BILL,ADVANCE_BILL,CS_PANELFILTER_ID,CS_PANELFILTERBUTTON_ID,button_cust_id_ref,CS_PFB_STATUS,CS_BSTATUS)"
					+ " VALUES(0,0,sysdate,sysdate,0,0,'Y'," + " 'Y','Y','Y','Y'," + "'Y','Y','Y','Y','Y'," + "'Y','Y',"
					+ recID + "," + recID + "," + custId + "," + nvlStatus + ",case when " + batch + " = 26 OR " + batch
					+ " = 36 then 2 else case when " + nvlStatus + "<> 2 and " + nvlStatus + " > -1 then 1 else 0 end end)";
			execute(q);
		} catch (SQLException e) {
			log.log(Level.SEVERE, "Panel button", e);
			return false;
		}
		return true;
	}

	// ------------------------------------------------------------ Bill Installments

	/**
	 * was RunProcess, branch pid == 1000366 (Compiere: prt_bln_setDoc + StartWindowFromProcess). Step 1: checks, helper
	 * rows for a new panel id, then open AD window 1000409 filtered to that id. Callouts and Submit are not ported yet.
	 */
	private String billInstalment(int recID, int userId) {
		int cust = BillInstalment.customerOf(recID);
		int office = BillInstalment.officeOf(userId);
		BillInstalment.checkEligibility(cust, office);

		// same id source as Compiere (Oracle sequence), never AD_Sequence
		int newRec = CsSequence.nextId(CsSequence.SEQ_CUSTOMERDETAIL);
		BillInstalment.assertIdFree(newRec); // nothing written yet, nothing is cleaned up when this fails
		try {
			if (!customerDetails(newRec, cust, BillInstalment.T_CUSTOMERDETAIL, false))
				throw new AdempiereException("Error Code(5010): Customer Record Not Found.");
			if (!setMeterDetail(newRec, BillInstalment.T_METERINFO))
				throw new AdempiereException("Could not load the meter details");
			BillInstalment.prepare(newRec, cust);
		} catch (RuntimeException e) {
			BillInstalment.cleanup(newRec);
			throw e;
		}
		if (log.isLoggable(Level.INFO))
			log.info("Bill Instalment: customer=" + cust + " panel=" + recID + " newRec=" + newRec + " office=" + office);
		BillInstalmentWindow.open(getProcessInfo(), BillInstalment.AD_WINDOW_ID, BillInstalment.T_CUSTOMERDETAIL, newRec);
		return "";
	}

	// ---------------------------------------------------------- Withdraw Installments

	/**
	 * was RunProcess, branch pid == 1000354 (Compiere: prt_bln_setDoc(WBI) + StartWindowFromProcess 1000414): checks (5051 when no
	 * instalment remains, form already in process), helper rows for a new panel id, then open AD window 1000414 filtered to that id.
	 */
	private String withdrawInstalment(int recID) {
		int cust = BillInstalment.customerOf(recID);
		WithdrawInstalment.checkEligibility(cust);

		// same id source as Compiere (Oracle sequence), never AD_Sequence
		int newRec = CsSequence.nextId(CsSequence.SEQ_CUSTOMERDETAIL);
		WithdrawInstalment.assertIdFree(newRec); // nothing written yet, nothing is cleaned up when this fails
		try {
			if (!customerDetails(newRec, cust, BillInstalment.T_CUSTOMERDETAIL, false))
				throw new AdempiereException("Error Code(5010): Customer Record Not Found.");
			if (!setMeterDetail(newRec, BillInstalment.T_METERINFO))
				throw new AdempiereException("Could not load the meter details");
			WithdrawInstalment.prepare(newRec, cust);
		} catch (RuntimeException e) {
			WithdrawInstalment.cleanup(newRec);
			throw e;
		}
		if (log.isLoggable(Level.INFO))
			log.info("Withdraw Instalment: customer=" + cust + " panel=" + recID + " newRec=" + newRec);
		BillInstalmentWindow.open(getProcessInfo(), WithdrawInstalment.AD_WINDOW_ID, BillInstalment.T_CUSTOMERDETAIL, newRec);
		return "";
	}

	// ---------------------------------------------------------- Due Date Extension

	/**
	 * was RunProcess, branch pid == 1000343 (Compiere: tariff check for service centres, prt_bln_isDocInProcess, prt_bln_setDoc(DDE) +
	 * StartWindowFromProcess 1000127): checks, helper rows for a new panel id, then open AD window 1000127 filtered to that id.
	 */
	private String dueDateExtension(int recID, int userId) {
		int cust = BillInstalment.customerOf(recID);
		int office = BillInstalment.officeOf(userId); // was plb_int_returnOUid
		DueDateExtension.checkEligibility(cust, office);

		// same id source as Compiere (Oracle sequence), never AD_Sequence
		int newRec = CsSequence.nextId(CsSequence.SEQ_CUSTOMERDETAIL);
		DueDateExtension.assertIdFree(newRec); // nothing written yet, nothing is cleaned up when this fails
		try {
			if (!customerDetails(newRec, cust, BillInstalment.T_CUSTOMERDETAIL, false))
				throw new AdempiereException("Error Code(5010): Customer Record Not Found.");
			if (!setMeterDetail(newRec, BillInstalment.T_METERINFO))
				throw new AdempiereException("Could not load the meter details");
			DueDateExtension.prepare(newRec, cust, office);
		} catch (RuntimeException e) {
			DueDateExtension.cleanup(newRec);
			throw e;
		}
		if (log.isLoggable(Level.INFO))
			log.info("Due Date Extension: customer=" + cust + " panel=" + recID + " newRec=" + newRec + " office=" + office);
		BillInstalmentWindow.open(getProcessInfo(), DueDateExtension.AD_WINDOW_ID, BillInstalment.T_CUSTOMERDETAIL, newRec);
		return "";
	}

	// ---------------------------------------------------------- Adjust PTV Fee

	/**
	 * was RunProcess, branch pid == 1000356 (Compiere: Govt customer check 5060, prt_bln_isDocInProcess, prt_bln_setDoc(PTVFA) +
	 * StartWindowFromProcess 1000385): checks, helper rows for a new panel id, then open AD window 1000385 filtered to that id.
	 */
	private String ptvFeeAdjustment(int recID) {
		int cust = BillInstalment.customerOf(recID);
		PtvFeeAdjustment.checkEligibility(cust);

		int newRec = CsSequence.nextId(CsSequence.SEQ_CUSTOMERDETAIL);
		PtvFeeAdjustment.assertIdFree(newRec);
		try {
			if (!customerDetails(newRec, cust, BillInstalment.T_CUSTOMERDETAIL, false))
				throw new AdempiereException("Error Code(5010): Customer Record Not Found.");
			if (!setMeterDetail(newRec, BillInstalment.T_METERINFO))
				throw new AdempiereException("Could not load the meter details");
			PtvFeeAdjustment.prepare(newRec, cust);
		} catch (RuntimeException e) {
			PtvFeeAdjustment.cleanup(newRec);
			throw e;
		}
		if (log.isLoggable(Level.INFO))
			log.info("Adjust PTV Fee: customer=" + cust + " panel=" + recID + " newRec=" + newRec);
		BillInstalmentWindow.open(getProcessInfo(), PtvFeeAdjustment.AD_WINDOW_ID, BillInstalment.T_CUSTOMERDETAIL, newRec);
		return "";
	}

	// ------------------------------------------------------ WE Free Supply

	/**
	 * was RunProcess, branch pid == 1000358 (Compiere: tariff / lock checks 5052 / 5053, prt_bln_isDocInProcess_update, prt_bln_setDoc(WEFS) +
	 * StartWindowFromProcess 1000422): checks, helper rows for a new panel id, then open AD window 1000422 filtered to that id.
	 */
	private String weFreeSupply(int recID) {
		int cust = BillInstalment.customerOf(recID);
		WapdaEmpFreeSupply.checkEligibility(cust);

		int newRec = CsSequence.nextId(CsSequence.SEQ_CUSTOMERDETAIL);
		WapdaEmpFreeSupply.assertIdFree(newRec);
		try {
			if (!customerDetails(newRec, cust, BillInstalment.T_CUSTOMERDETAIL, false))
				throw new AdempiereException("Error Code(5010): Customer Record Not Found.");
			if (!setMeterDetail(newRec, BillInstalment.T_METERINFO))
				throw new AdempiereException("Could not load the meter details");
			WapdaEmpFreeSupply.prepare(newRec, cust);
		} catch (RuntimeException e) {
			WapdaEmpFreeSupply.cleanup(newRec);
			throw e;
		}
		if (log.isLoggable(Level.INFO))
			log.info("WE Free Supply: customer=" + cust + " panel=" + recID + " newRec=" + newRec);
		BillInstalmentWindow.open(getProcessInfo(), WapdaEmpFreeSupply.AD_WINDOW_ID, BillInstalment.T_CUSTOMERDETAIL, newRec);
		return "";
	}

	// ---------------------------------------------------- Change MDI History

	/**
	 * was RunProcess, branch pid == 1002703 (Compiere: tariff must have 2 time slices, no in-process check, prt_bln_setDoc(CMH) +
	 * StartWindowFromProcess 1001173): helper rows for a new panel id, then open AD window 1001173 filtered to that id.
	 */
	private String changeMdiHistory(int recID) {
		int cust = BillInstalment.customerOf(recID);
		ChangeMdiHistory.checkEligibility(cust);
		int newRec = CsSequence.nextId(CsSequence.SEQ_CUSTOMERDETAIL);
		ChangeMdiHistory.assertIdFree(newRec);
		try {
			if (!customerDetails(newRec, cust, BillInstalment.T_CUSTOMERDETAIL, false))
				throw new AdempiereException("Error Code(5010): Customer Record Not Found.");
			if (!setMeterDetail(newRec, BillInstalment.T_METERINFO))
				throw new AdempiereException("Could not load the meter details");
			ChangeMdiHistory.prepare(newRec, cust);
		} catch (RuntimeException e) {
			ChangeMdiHistory.cleanup(newRec);
			throw e;
		}
		if (log.isLoggable(Level.INFO))
			log.info("Change MDI History: customer=" + cust + " panel=" + recID + " newRec=" + newRec);
		BillInstalmentWindow.open(getProcessInfo(), ChangeMdiHistory.AD_WINDOW_ID, BillInstalment.T_CUSTOMERDETAIL, newRec);
		return "";
	}

	// ---------------------------------------------------------- Withdraw LPS

	/**
	 * was RunProcess, branch pid == 1000360 (Compiere: prt_bln_isDocInProcess, prt_bln_setDoc(WLPS) + StartWindowFromProcess 1000403).
	 */
	private String withdrawLps(int recID) {
		int cust = BillInstalment.customerOf(recID);
		WithdrawLps.checkEligibility(cust);
		int newRec = CsSequence.nextId(CsSequence.SEQ_CUSTOMERDETAIL);
		WithdrawLps.assertIdFree(newRec);
		try {
			if (!customerDetails(newRec, cust, BillInstalment.T_CUSTOMERDETAIL, false))
				throw new AdempiereException("Error Code(5010): Customer Record Not Found.");
			if (!setMeterDetail(newRec, BillInstalment.T_METERINFO))
				throw new AdempiereException("Could not load the meter details");
			WithdrawLps.prepare(newRec, cust);
		} catch (RuntimeException e) {
			WithdrawLps.cleanup(newRec);
			throw e;
		}
		if (log.isLoggable(Level.INFO))
			log.info("Withdraw LPS: customer=" + cust + " panel=" + recID + " newRec=" + newRec);
		BillInstalmentWindow.open(getProcessInfo(), WithdrawLps.AD_WINDOW_ID, BillInstalment.T_CUSTOMERDETAIL, newRec);
		return "";
	}

	// ------------------------------------------------- Finalized queue View Details

	/**
	 * was RunProcess, branch pid == 1000508 "Finalized Queue VIEW DETAIL" (E:\cs\pbl_cls_CSPanelFilterButton.java line 935): the selected
	 * CS_FQUEUE row of the filter, status always 'Approved' (Compiere, also for rejected documents), then prt_bln_setDoc of this class with
	 * ViewDetail=1 and the read-only form of the document's window. Ported types: Bill Instalment (1000409), Withdrawal of Instalment (1000414),
	 * Due Date Extension (1000127). CP-52 (pbl_cls_CP52.pbl_int_ViewDetail, live-table loader) and the other types answer "not yet ported".
	 * Compiere took the first selected row; the button is enabled only for exactly one (@NO_OF_REC@!1), so more than one is refused here.
	 */
	private String finalizedViewDetail(int filterId, int userId) {
		int selected = DB.getSQLValue(null, "SELECT COUNT(*) FROM CS_FQueue WHERE Selected='Y' AND CS_QUEUEFILTER_ID=?", filterId);
		if (selected < 1)
			throw new AdempiereException("Please select a transaction first.");
		if (selected > 1)
			throw new AdempiereException("Please select only one transaction to view its detail.");
		List<Object> row = DB.getSQLValueObjectsEx(null, "SELECT CUSTOMERID, UPDATETYPE, Doc_ID FROM CS_FQueue "
				+ "WHERE Selected='Y' AND CS_QUEUEFILTER_ID=?", filterId);
		if (row == null || row.size() < 3)
			throw new AdempiereException("The selected row was not found.");
		int cust = row.get(0) instanceof Number ? ((Number) row.get(0)).intValue() : 0;
		String type = row.get(1) == null ? "" : row.get(1).toString().trim();
		int docId = row.get(2) instanceof Number ? ((Number) row.get(2)).intValue() : 0;
		final String status = "Approved"; // Compiere: 'Approved' Sts

		boolean bi = BillInstalment.DOC_TYPE.equalsIgnoreCase(type);
		boolean wbi = WithdrawInstalment.DOC_TYPE.equalsIgnoreCase(type);
		boolean dde = DueDateExtension.DOC_TYPE.equalsIgnoreCase(type);
		boolean ptv = PtvFeeAdjustment.isPtv(type);
		boolean wefs = WapdaEmpFreeSupply.isWefs(type);
		boolean cmh = ChangeMdiHistory.isCmh(type);
		boolean wlps = WithdrawLps.isWlps(type);
		if (!bi && !wbi && !dde && !ptv && !wefs && !cmh && !wlps)
			throw new AdempiereException("View Details for " + (type.isEmpty() ? "this transaction type" : type)
					+ " is not yet ported to iDempiere");
		if (cust <= 0 || docId <= 0)
			throw new AdempiereException("The selected row has no customer or document (CUSTOMERID=" + cust + ", DOC_ID=" + docId + ").");

		// same id source as Compiere (Oracle sequence), never AD_Sequence
		int newRec = CsSequence.nextId(CsSequence.SEQ_CUSTOMERDETAIL);
		if (bi)
			BillInstalment.assertIdFree(newRec);
		else if (wbi)
			WithdrawInstalment.assertIdFree(newRec);
		else if (ptv)
			PtvFeeAdjustment.assertIdFree(newRec);
		else if (wefs)
			WapdaEmpFreeSupply.assertIdFree(newRec);
		else if (cmh)
			ChangeMdiHistory.assertIdFree(newRec);
		else if (wlps)
			WithdrawLps.assertIdFree(newRec);
		else
			DueDateExtension.assertIdFree(newRec);
		int windowId;
		try {
			if (!customerDetails(newRec, cust, BillInstalment.T_CUSTOMERDETAIL, false))
				throw new AdempiereException("Error Code(5010): Customer Record Not Found.");
			if (!setMeterDetail(newRec, BillInstalment.T_METERINFO))
				throw new AdempiereException("Could not load the meter details");
			if (bi) {
				BillInstalment.prepareViewDetailFinalized(newRec, cust, docId, status);
				windowId = BillInstalment.AD_WINDOW_ID;
			} else if (wbi) {
				WithdrawInstalment.prepareViewDetail(newRec, cust, docId, status);
				windowId = WithdrawInstalment.AD_WINDOW_ID;
			} else if (ptv) {
				PtvFeeAdjustment.prepareViewDetail(newRec, cust, docId, status);
				windowId = PtvFeeAdjustment.AD_WINDOW_ID;
			} else if (wefs) {
				WapdaEmpFreeSupply.prepareViewDetail(newRec, cust, docId, status);
				windowId = WapdaEmpFreeSupply.AD_WINDOW_ID;
			} else if (cmh) {
				ChangeMdiHistory.prepareFinalized(newRec, cust, docId, status);
				windowId = ChangeMdiHistory.AD_WINDOW_ID_VIEW;
			} else if (wlps) {
				WithdrawLps.prepareViewDetail(newRec, cust, docId, status);
				windowId = WithdrawLps.AD_WINDOW_ID;
			} else {
				DueDateExtension.prepareViewDetailFinalized(newRec, cust, docId, status, BillInstalment.officeOf(userId));
				windowId = DueDateExtension.AD_WINDOW_ID;
			}
		} catch (RuntimeException e) {
			if (bi)
				BillInstalment.cleanup(newRec);
			else if (wbi)
				WithdrawInstalment.cleanup(newRec);
			else if (ptv)
				PtvFeeAdjustment.cleanup(newRec);
			else if (wefs)
				WapdaEmpFreeSupply.cleanup(newRec);
			else if (cmh)
				ChangeMdiHistory.cleanup(newRec);
			else if (wlps)
				WithdrawLps.cleanup(newRec);
			else
				DueDateExtension.cleanup(newRec);
			throw e;
		}
		if (log.isLoggable(Level.INFO))
			log.info("Finalized View Details " + type + ": filter=" + filterId + " customer=" + cust + " doc=" + docId + " newRec=" + newRec);
		BillInstalmentWindow.open(getProcessInfo(), windowId, BillInstalment.T_CUSTOMERDETAIL, newRec);
		return "";
	}

	/**
	 * Used by {@link CSPanelFilterButtonDataEntry} (Queue "View Detail"): fills CS_CUSTOMERDETAIL and CS_METERINFO of the customer
	 * under the new panel id with exactly the code of the Bill Instalments button. Additive: does not change any existing branch.
	 * @return false when the customer was not found
	 */
	boolean fillCustomerAndMeter(int newRec, int cust, int clientId, int orgIdValue, int userId) {
		this.orgId = orgIdValue;
		csFilter.setConstants(clientId, orgIdValue, userId);
		if (!customerDetails(newRec, cust, BillInstalment.T_CUSTOMERDETAIL, false))
			return false;
		return setMeterDetail(newRec, BillInstalment.T_METERINFO);
	}

	// ------------------------------------------------------------------ Reset

	/** was RunProcess, branch pid == 1000860 */
	private String reset(int recID) {
		if (!resetPanel(recID))
			throw new AdempiereException("Could not reset the panel");
		refreshTabs();
		return "";
	}

	/** was prt_bln_resetPanel */
	private boolean resetPanel(int recID) {
		try {
			execute("update CS_PANELFILTER set CUSTOMERID = null,REFERENCENO = null where CS_PanelFilter_ID = " + recID);
			execute("delete from cs_customerdetails where CS_PanelFilter_ID = " + recID);
			execute("delete from CS_MeterInfo where CS_PanelFilter_ID = " + recID);
			execute("delete from CS_PANELFILTERBUTTON where CS_PanelFilter_ID = " + recID);
		} catch (SQLException e) {
			log.log(Level.SEVERE, "Reset panel", e);
			return false;
		}
		return true;
	}

	// ---------------------------------------------------------------- helpers

	/** was pi.refreshWindow(n): reload the tabs on the UI thread */
	private void refreshTabs() {
		ProcessWindowRefresh.refreshAllTabs(getProcessInfo());
	}

	/** was executeUpdate(String): autocommit statement, no process transaction (as in Compiere) */
	private static void execute(String sql) throws SQLException {
		Statement st = null;
		try {
			st = DB.createStatement();
			st.executeUpdate(sql);
		} finally {
			DB.close(st);
		}
	}

	/** was pbl_int_getUnits(custID): total KWH units of the customer account */
	private static int getUnits(int pCustId) {
		return Math.max(0, DB.getSQLValue(null,
				"SELECT NVL(CA_TotalKWHUnits,0) FROM tbl_md_CustomerAccount WHERE ca_cust_id_ref = ?", pCustId));
	}

	/** was pbl_str_Month */
	private static String month(int m) {
		return m >= 1 && m <= 12 ? MONTHS[m - 1] : "";
	}

	private static int parseInt(String s) {
		try {
			return Integer.parseInt(s.trim());
		} catch (Exception e) {
			return 0;
		}
	}

	/** SQL string literal, SQL null for null */
	private static String quote(String s) {
		return s == null ? "null" : "'" + s.replace("'", "''") + "'";
	}
}
