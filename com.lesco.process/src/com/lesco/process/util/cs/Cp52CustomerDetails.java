package com.lesco.process.util.cs;

import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.HashMap;

import org.compiere.util.CLogger;
import org.compiere.util.DB;
import org.compiere.util.Env;

import com.lesco.process.util.CsFilter;

/**
 * Customer data for the CP-52 copy: <code>org.compiere.cs.pbl_cls_CustomerDetail</code> (E:\cs source) and
 * <code>org.compiere.mu.pbl_cls_CustomerDetailsLoader.pbl_bln_LoadCustomerDetails</code>, PARENT_TAB branch only
 * (ported from decompiled Compiere.jar).
 * <p>
 * SQL text, column lists and value formatting are unchanged, including the unescaped quotes of
 * <code>pvt_MakeQueryValue</code> (a customer name containing an apostrophe makes the insert fail, as in Compiere;
 * the CP-52 is then rolled back as a whole).
 */
public final class Cp52CustomerDetails {

	private static final CLogger log = CLogger.getCLogger(Cp52CustomerDetails.class);

	private Cp52CustomerDetails() {
	}

	// ======================================================================== pbl_cls_CustomerDetail

	/** was pbl_str_Month (pbl_cls_CSPanelFilterButton): "Jan " ... "Dec ", "" otherwise */
	static String month(int m) {
		String[] names = { "Jan ", "Feb ", "Mar ", "Apr ", "May ", "Jun ", "Jul ", "Aug ", "Sep ", "Oct ", "Nov ", "Dec " };
		return (m >= 1 && m <= 12) ? names[m - 1] : "";
	}

	/** was pbl_int_getUnits */
	static int getUnits(int custId) {
		int res = 0;
		String query = "SELECT NVL(CA_TotalKWHUnits,0) FROM tbl_md_CustomerAccount WHERE ca_cust_id_ref=" + custId + "";
		Statement stm = null;
		ResultSet rst = null;
		try {
			stm = DB.createStatement();
			rst = stm.executeQuery(query);
			if (rst.next())
				res = rst.getInt(1);
		} catch (Exception e) {
			log.warning("getUnits: " + e);
		} finally {
			DB.close(rst, stm);
		}
		return res;
	}

	/** was pbl_hmp_getCustomerDetail. Returns null when the customer is not found. */
	static HashMap<String, String> getCustomerDetail(int custId) throws Exception {
		Cp52Document doc = new Cp52Document();

		int dueDate = 0, sysDate = 0;
		String dateCheck = "SELECT NVL(TO_CHAR(CA_CURRENTDUEDATE,'YYYYMMDD'),0) , TO_CHAR(SYSDATE,'YYYYMMDD')   "
				+ " FROM LESCOPROD.TBL_MD_CUSTOMERACCOUNT WHERE CA_CUST_ID_rEF = " + custId + "   ";
		doc.setQuery(dateCheck);
		// no try/catch in Compiere either: no account row -> NumberFormatException -> CP-52 aborted
		dueDate = Integer.parseInt(doc.executeQuery(1));
		sysDate = Integer.parseInt(doc.executeQuery(2));

		String query = "Select LPAD(b.B_No,2,'0')||'-'||o.ou_Code||'-'||LPAD(cust_consumerNo,7,'0') REF_NO,\n"
				+ " NVL(CUST_OLD_REFNO,' ') OLD_REF_NO,Cust_Id CUSTOMER_NO,"
				+ " to_char(cust_dateofconnection,'yyyy-MM-DD') CONNECTION_DATE,"
				+ " cust_name Name,"
				+ " trim(cust_address1)||' '||trim(cust_address2) ADDRESS,\n"
				+ " Cust_NIC NIC,"
				+ " NVL(Cust_GST,' ') GST,"
				+ " NVL(cust_NTN,' ') NTN,"
				+ " NVL(cust_occupant_cnic,0) OCCUPANT_CNIC,\n"
				+ " Trf_Abbreviation TARIFF,"
				+ " NVL(cust_load,0) LOAD,"
				+ " NVL(cust_TotalSecurity,0)  SECURITY_AMOUNT , NVL(cust_totalbankguarantee,0) BANKGRUANTEE,\n"
				+ " NVL(cust_ElectricityDuty,0) ELECTRICITY_DUTY,"
				+ " NVL(SCC_CODE||'-'||scc_Description,' ') Classification,\n"
				+ " NVL(Cust_SeasonalCode,0) SEASON_STATUS,\n"
				+ " NVL(cust_NoofAcs,0) NO_OF_ACS,"
				+ " NVL(cust_noofTvSets,0) NO_OF_TVS,"
				+ " NVL(cust_ruralUrban,1) RURAL_URBAN ,"
				+ " case when  NVL(cust_ruralUrban,1) = 0 then 'R' ELSE 'U' END AS RURAL_URBAN_1,\n"
				+ " NVL((Select GDC_Name FROM tbl_md_GovtDeptCodes WHERE cust_Gdc_Id_Ref = GDC_id),' ') GOVT_DEPARTMENT, \n"
				+ " NVL(Cust_IncomeTaxCode,0) IT_EXEMPTION, \n"
				+ " NVL(CUST_STATUS,'0') PRESENT_OCCUPANT,"
				+ " NVL(" + getUnits(custId) + ",0) UNIT_BILLED \n"
				+ " FROM "
				+ " Tbl_MD_Customers inner join tbl_md_StandardClassCodes on cust_scc_id_ref = scc_id and Cust_id = " + custId
				+ " inner join tbl_md_tariffs t on cust_trf_id_ref = trf_id \n "
				+ " inner join tbl_md_Batches b on cust_b_id_ref = b_id "
				+ " inner join tbl_md_OperationUnits o on cust_ou_id_ref = ou_id \n "
				+ " where Cust_id = " + custId;

		HashMap<String, String> hmp = new HashMap<>();
		Statement stm = null;
		try {
			hmp = new CsFilter().executeSelectQuery(query);
			if (hmp == null)
				return null;
			String q1 = "Select Cust_connectionType from tbl_md_customers where cust_id=" + custId;
			String q2 = "Select count(*) from tbl_md_customerMeterDetails where cmd_cust_id_ref=" + custId;
			String col1 = "2";
			int meters = 0;
			ResultSet rs = null;
			stm = DB.createStatement();
			rs = stm.executeQuery(q1);
			if (rs.next())
				col1 = rs.getString(1);
			rs = stm.executeQuery(q2);
			if (rs.next())
				meters = rs.getInt(1);
			if (!col1.equals("1"))
				meters = meters / 3;
			hmp.put("NO_OF_MTR_SET", "" + meters);
			q2 = "Select ca_LastpaymentAmount||' on '|| CA_LastPaymentDate||' at '||( SELECT BB_Name FROM tbl_md_banksbranches WHERE bb_id = ca_lastpaymentbb_id_ref  ) payment,Billcyc_Month,ca_CurrentDueDate,Ca_TotalDeferredAmount,ca_Unpaiddebt,ca_TotalAccountBalance from tbl_md_customerAccount "
					+ " inner join tbl_md_billingcycles on ca_billcyc_id_ref=billcyc_id "
					+ " AND ca_cust_id_ref=" + custId + "";
			rs = stm.executeQuery(q2);
			if (rs.next()) {
				String s = rs.getString(1);
				hmp.put("LAST_BILL_PAID", s);
				s = "";
				java.util.Date dd = rs.getDate(2);
				Calendar clndr = new GregorianCalendar();
				clndr.setTime(dd);
				s = month(clndr.get(Calendar.MONTH) + 1) + "-" + (clndr.get(Calendar.YEAR));
				hmp.put("BILLING_MONTH", s);
				try {
					s = rs.getDate(3).toString();
				} catch (Exception e) {
					s = (new java.sql.Date((new java.util.Date()).getTime())).toString();
				}
				hmp.put("DUE_DATE", s);
				int v = rs.getInt(4);
				hmp.put("DISPUTED_AMNT", "" + v);
				v = rs.getInt(5);
				hmp.put("UNPAID_DEBT", "" + v);
				v = rs.getInt(6);
				hmp.put("BILL_AMOUNT", "" + v);
			}
			rs = stm.executeQuery("Select CI_REMAININGINSTALLMENTS from tbl_md_customerInstallments where ci_InstallmentType=11 and CI_Cust_Id_Ref=" + custId);
			if (rs.next()) {
				int v = rs.getInt(1);
				hmp.put("INSTALMENT", "" + v);
			}
			rs = stm.executeQuery("SELECT To_Char(UBSD_MRFINALDATE,'dd-Mon-YYYY') FROM TBL_BILLINGSCHEDULEDETAIL inner join tbl_doc_index on doc_id = ubsd_doc_id_ref AND doc_docs_id_ref = 37 AND DOC_CURRENTVERSION = UBSD_VERSION  AND ubsd_b_id_ref  =(select cust_b_id_ref FROM tbl_md_customers WHERE cust_id = "
					+ custId + ") AND doc_billcyc_id_ref = (select ca_billcyc_id_ref FROM tbl_md_customeraccount WHERE ca_cust_id_ref = " + custId + ")");
			if (rs.next()) {
				String v = rs.getString(1);
				hmp.put("READING_DATE", "" + v);
			}

			String arrear;
			if (sysDate > dueDate)
				arrear = " SELECT NVL((SELECT ROUND(Sum(CBC_BILLINGCOMPONENTAMOUNT)) \n "
						+ "  FROM tbl_md_customerBillcomponents \n "
						+ "  INNER JOIN TBL_MD_BILLINGCOMPONENTS ON BC_ID = CBC_BC_ID_REF AND BC_ISSUBSIDY = 0 \n "
						+ "  WHERE \n "
						+ "  CBC_TYPE  in ( 2,32,35,36) AND \n "
						+ " 	CBC_CUST_ID_REF = " + custId + "),0    ) Arrears FROM dual \n ";
			else
				arrear = " SELECT NVL((SELECT ROUND(Sum(CBC_BILLINGCOMPONENTAMOUNT)) \n "
						+ "  FROM tbl_md_customerBillcomponents \n "
						+ "  INNER JOIN TBL_MD_BILLINGCOMPONENTS ON BC_ID = CBC_BC_ID_REF AND BC_ISSUBSIDY = 0 \n "
						+ "  WHERE  CBC_TYPE  in ( 1,2,11,31,32,33,34,35,36) AND \n "
						+ " 	CBC_CUST_ID_REF = " + custId + "),0    ) Arrears FROM dual \n ";
			rs = stm.executeQuery(arrear);
			if (rs.next()) {
				String v = rs.getString(1);
				hmp.put("ARREARS_AGE", v);
			}
			rs.close();
		} catch (Exception e) {
			// Compiere: e.printStackTrace() and return the partly filled map
			log.log(java.util.logging.Level.WARNING, "getCustomerDetail " + custId, e);
		} finally {
			DB.close(stm);
		}
		return hmp;
	}

	// ======================================================================== pbl_cls_CustomerDetailsLoader

	/**
	 * was pbl_bln_LoadCustomerDetails(custId, recId, PARENT_TAB): returns the INSERT statements for
	 * CU_NAMECONTACTS_DETAIL and one CU_NAMECONTACTS_METERS row per meter.
	 */
	public static ArrayList<String> loadCustomerDetails(int custId, int recId) throws Exception {
		return load(custId, recId, false);
	}

	/**
	 * was pbl_bln_LoadCustomerDetails(custId, filterId, CHILD_TAB) (Customer Updates Panel, window 1000340): returns the
	 * INSERT statements for CU_PANEL_DETAIL (new id from AD_Sequence "cu_panel_detail") and one CU_PANEL_METERS row per
	 * meter (ids from AD_Sequence "cu_panel_meters"), both linked by CU_PANEL_FILTER_ID.
	 */
	public static ArrayList<String> loadPanelDetails(int custId, int filterId) throws Exception {
		return load(custId, filterId, true);
	}

	private static ArrayList<String> load(int custId, int recId, boolean panel) throws Exception {
		String custDetailsTable = "cu_namecontacts_detail";
		String meterDetailsTable = "CU_NAMECONTACTS_METERS";
		String cdPKColumn = "cu_namecontacts_detail_id,";
		String cdPKValue = recId + ",";
		String cdParentColumn = "";
		String cdParentValue = "";
		String mdParentColumn = "cu_namecontacts_detail_id,";
		String mdParentValue = recId + ",";
		if (panel) {
			custDetailsTable = "cu_panel_detail";
			meterDetailsTable = "cu_panel_meters";
			cdPKColumn = "cu_panel_detail_id,";
			cdPKValue = DB.getNextID(Env.getCtx(), "cu_panel_detail", null) + ",";
			cdParentColumn = "cu_panel_filter_id,";
			cdParentValue = recId + ",";
			mdParentColumn = "cu_panel_filter_id,";
			mdParentValue = recId + ",";
		}

		ArrayList<String> list = new ArrayList<>();
		// NPE when the customer is not found, as in Compiere (the caller rolls back and reports)
		HashMap<String, String> hm = getCustomerDetail(custId);
		if (hm == null)
			throw new NullPointerException("Customer " + custId + " not found while loading the customer details");
		log.fine(">>>>>>>" + hm);
		String connDate = q(hm.get("CONNECTION_DATE"));
		if (!connDate.equals("null"))
			connDate = "to_date(" + connDate.substring(0, 11) + "','yyyy-MM-dd')";
		String dueDate = q(hm.get("DUE_DATE"));
		if (!dueDate.equals("null"))
			dueDate = "to_date(" + dueDate + ",'yyyy-MM-dd')";

		list.add("insert into  \n " + custDetailsTable + "(" + cdPKColumn + cdParentColumn + "PRESENTOCCUPANT,  \n"
				+ "CUSTOMERID," + "REFERENCENO," + "CONNECTIONDATE," + "OLD_REF_NO,  " + "NAME," + "ADDRESS," + "NIC," + "NTN," + "GST,"
				+ "occupant_cnic ,\n" + "TARIFF, \n" + "LOAD," + "SECURITY_AMOUNT," + "BANK_GRUANTEE," + "ELECTRICITY_DUTY,"
				+ "CLASSIFICATION," + "SEASON_STATUS," + "NO_OF_MTR_SET," + "READING_DATE," + "RURAL_URBAN, \n" + "AREAS_AGE,"
				+ "DISPUTED_AMNT,\n" + "DETECTION_BILL," + "NO_OF_ACS," + "NO_OF_TVS," + "IT_EXEMPTION," + "BILLING_MONTH, \n"
				+ "INSTALMENT," + "UNPAID_DEBT," + "DUE_DATE," + "BILL_AMOUNT," + "UNIT_BILLED," + "GOVT_DEPARTMENT, \n"
				+ "LAST_BILL_PAID," + "AD_ORG_ID,CREATED,UPDATED,CREATEDBY,UPDATEDBY,ISACTIVE,AD_CLIENT_ID)values(  \n"
				+ cdPKValue + cdParentValue + q(hm.get("PRESENT_OCCUPANT")) + ", \n" + q(hm.get("CUSTOMER_NO")) + ", \n"
				+ q(hm.get("REF_NO")) + ", \n" + connDate + ", \n" + q(hm.get("OLD_REF_NO")) + ", \n" + q(hm.get("NAME")) + ", \n"
				+ q(hm.get("ADDRESS")) + ", \n" + q(hm.get("NIC")) + ", \n" + q(hm.get("NTN")) + ", \n" + q(hm.get("GST")) + ", \n"
				+ q(hm.get("OCCUPANT_CNIC")) + ", \n" + q(hm.get("TARIFF")) + ", \n" + q(hm.get("LOAD")) + ", \n"
				+ q(hm.get("SECURITY_AMOUNT")) + ", \n" + q(hm.get("BANKGRUANTEE")) + ", \n" + q(hm.get("ELECTRICITY_DUTY")) + ","
				+ q(hm.get("CLASSIFICATION")) + ", \n" + q(hm.get("SEASON_STATUS")) + ", \n" + q(hm.get("NO_OF_MTR_SET")) + ", \n"
				+ q(hm.get("READING_DATE")) + "," + q(hm.get("RURAL_URBAN_1")) + ", \n" + q(hm.get("ARREARS_AGE")) + ", \n"
				+ q(hm.get("DISPUTED_AMNT")) + "," + "''," + q(hm.get("NO_OF_ACS")) + ", \n" + q(hm.get("NO_OF_TVS")) + ","
				+ q(hm.get("IT_EXEMPTION")) + "," + q(hm.get("BILLING_MONTH")) + ", \n" + q(hm.get("INSTALMENT")) + ","
				+ q(hm.get("UNPAID_DEBT")) + "," + dueDate + "," + q(hm.get("BILL_AMOUNT")) + ", \n" + q(hm.get("UNIT_BILLED")) + ","
				+ q(hm.get("GOVT_DEPARTMENT")) + "," + q(hm.get("LAST_BILL_PAID")) + ", \n" + "0,sysdate,sysdate,0,0,'Y',0)");

		String meterStatusQuery = "select cmd_meterstatus from tbl_md_customermeterdetails where cmd_cust_id_ref=" + custId
				+ "  order by cmd_setno, cmd_metercategory";
		int meterStatus = Cp52Document.getIntFromSelectQuery(meterStatusQuery);
		String selectMeter = "";
		if (meterStatus < 0)
			selectMeter = "select * from tbl_md_customermeterdetails where  cmd_meterstatus<0 and cmd_cust_id_ref=" + custId
					+ "  order by cmd_setno, cmd_metercategory";
		if (meterStatus >= 0)
			selectMeter = "select * from tbl_md_customermeterdetails where  cmd_meterstatus>=0 and cmd_cust_id_ref=" + custId
					+ "  order by cmd_setno, cmd_metercategory";

		Cp52Document doc = new Cp52Document();
		try {
			if (!doc.addNewTable("tbl_md_customermeterdetails", selectMeter)) {
				log.warning("Could Not Add Tbl_Md_CustomerMeterDetails Table !!!");
			} else {
				while (doc.isNextRowAvailable("tbl_md_customermeterdetails")) {
					int meterId = panel ? DB.getNextID(Env.getCtx(), "cu_panel_meters", null) : Cp52Form.nextId(Cp52Form.SEQ_METERS);
					list.add("insert into " + meterDetailsTable + "(" + mdParentColumn + meterDetailsTable + "_ID, \n "
							+ "METERNUMBER, \n " + "MULTIPLYINGFACTOR, \n " + "PREVIOUSREADING, \n " + "PRESENTREADING, \n " + "UNITS, \n "
							+ "LOCATION, \n " + "METERSTATUS, \n " + "AD_CLIENT_ID, \n " + "AD_ORG_ID," + "ISACTIVE," + "CREATED," + "UPDATED,"
							+ "CREATEDBY," + "UPDATEDBY) values(" + mdParentValue + meterId + ", \n"
							+ q(doc.getData("tbl_md_customermeterdetails", "CMD_METERNUMBER")) + ", \n"
							+ q(doc.getData("tbl_md_customermeterdetails", "CMD_MULTIPLYINGFACTOR")) + ", \n"
							+ q(doc.getData("tbl_md_customermeterdetails", "CMD_PREVIOUSREADING")) + ", \n"
							+ q(doc.getData("tbl_md_customermeterdetails", "CMD_PRESENTREADING")) + ", \n"
							+ q(doc.getData("tbl_md_customermeterdetails", "CMD_PRESENTREADING")) + "-"
							+ q(doc.getData("tbl_md_customermeterdetails", "CMD_PREVIOUSREADING")) + ", \n"
							+ q(doc.getData("tbl_md_customermeterdetails", "CMD_ML_ID_REF")) + ", \n"
							+ meterStatusText(doc.getData("tbl_md_customermeterdetails", "CMD_METERSTATUS")) + ","
							+ "0,0,'Y',sysdate,sysdate,0,0)");
				}
			}
		} finally {
			doc.closeTables();
		}
		return list;
	}

	/**
	 * was plc_cls_CustomerOccupantEntry.pbl_bln_LoadCustomerDetails(custId, filterId, 2) (Occupant CNIC Entry Form, window 1001118):
	 * only the INSERT of CU_PANEL_DETAIL (new id from AD_Sequence "cu_panel_detail"), no meter rows. Column list as in that class: no
	 * OCCUPANT_CNIC, RURAL_URBAN from the key "RURAL_URBAN" (the panel loader uses "RURAL_URBAN_1").
	 */
	public static ArrayList<String> loadOccupantPanelDetail(int custId, int filterId) throws Exception {
		return loadOccupantPanelDetail(custId, filterId, DB.getNextID(Env.getCtx(), "cu_panel_detail", null));
	}

	/**
	 * same with the given CU_PANEL_DETAIL_ID: was pbl_cls_CustomerDetailsLoader.pbl_bln_LoadOccupantcustDtail(custId, recId, PARENT_TAB)
	 * (Customer Updates Queue, Edit / View Details of an Occupant CNIC document), where detail id = filter id = recId
	 */
	public static ArrayList<String> loadOccupantPanelDetail(int custId, int filterId, int id) throws Exception {
		HashMap<String, String> hm = getCustomerDetail(custId);
		if (hm == null)
			throw new NullPointerException("Customer " + custId + " not found while loading the customer details");
		String connDate = q(hm.get("CONNECTION_DATE"));
		if (!connDate.equals("null"))
			connDate = "to_date(" + connDate.substring(0, 11) + "','yyyy-MM-dd')";
		String dueDate = q(hm.get("DUE_DATE"));
		if (!dueDate.equals("null"))
			dueDate = "to_date(" + dueDate + ",'yyyy-MM-dd')";
		ArrayList<String> list = new ArrayList<>();
		list.add("insert into cu_panel_detail (cu_panel_detail_id ,cu_panel_filter_id ,PRESENTOCCUPANT,CUSTOMERID,REFERENCENO,CONNECTIONDATE,"
				+ "OLD_REF_NO,NAME,ADDRESS,NIC,NTN,GST,TARIFF,LOAD,SECURITY_AMOUNT,BANK_GRUANTEE,ELECTRICITY_DUTY,CLASSIFICATION,SEASON_STATUS,"
				+ "NO_OF_MTR_SET,READING_DATE,RURAL_URBAN,AREAS_AGE,DISPUTED_AMNT,DETECTION_BILL,NO_OF_ACS,NO_OF_TVS,IT_EXEMPTION,BILLING_MONTH,"
				+ "INSTALMENT,UNPAID_DEBT,DUE_DATE,BILL_AMOUNT,UNIT_BILLED,GOVT_DEPARTMENT,LAST_BILL_PAID,AD_ORG_ID,CREATED,UPDATED,CREATEDBY,"
				+ "UPDATEDBY,ISACTIVE,AD_CLIENT_ID)values(" + id + "," + filterId + "," + q(hm.get("PRESENT_OCCUPANT")) + ","
				+ q(hm.get("CUSTOMER_NO")) + "," + q(hm.get("REF_NO")) + "," + connDate + "," + q(hm.get("OLD_REF_NO")) + "," + q(hm.get("NAME"))
				+ "," + q(hm.get("ADDRESS")) + "," + q(hm.get("NIC")) + "," + q(hm.get("NTN")) + "," + q(hm.get("GST")) + ","
				+ q(hm.get("TARIFF")) + "," + q(hm.get("LOAD")) + "," + q(hm.get("SECURITY_AMOUNT")) + "," + q(hm.get("BANKGRUANTEE")) + ","
				+ q(hm.get("ELECTRICITY_DUTY")) + "," + q(hm.get("CLASSIFICATION")) + "," + q(hm.get("SEASON_STATUS")) + ","
				+ q(hm.get("NO_OF_MTR_SET")) + "," + q(hm.get("READING_DATE")) + "," + q(hm.get("RURAL_URBAN")) + "," + q(hm.get("ARREARS_AGE"))
				+ "," + q(hm.get("DISPUTED_AMNT")) + "," + "''," + q(hm.get("NO_OF_ACS")) + "," + q(hm.get("NO_OF_TVS")) + ","
				+ q(hm.get("IT_EXEMPTION")) + "," + q(hm.get("BILLING_MONTH")) + "," + q(hm.get("INSTALMENT")) + "," + q(hm.get("UNPAID_DEBT"))
				+ "," + dueDate + "," + q(hm.get("BILL_AMOUNT")) + "," + q(hm.get("UNIT_BILLED")) + "," + q(hm.get("GOVT_DEPARTMENT")) + ","
				+ q(hm.get("LAST_BILL_PAID")) + "," + "0,sysdate,sysdate,0,0,'Y',0)");
		return list;
	}

	/** was pvt_MakeMeterStatus */
	private static String meterStatusText(Object v) {
		if (v == null)
			return "null";
		if (v.toString().trim().equals(""))
			return "null";
		if (Integer.parseInt((String) v) < 0)
			return "'Disconnected'";
		return "'" + v + "'";
	}

	/** was pvt_MakeQueryValue (no quote escaping, as in Compiere) */
	private static String q(Object v) {
		if (v == null)
			return "null";
		return v.toString().trim().equals("") ? "null" : "'" + v + "'";
	}
}
