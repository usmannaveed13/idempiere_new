package com.lesco.process.util.cs;

import java.util.ArrayList;

import org.compiere.util.CLogger;

import com.lesco.process.util.CsSequence;

/**
 * Port of Compiere <code>org.compiere.cs.pbl_cls_CP52Document</code> (E:\cs source), restricted to what the
 * CP-52 button uses: the constructor, {@link #recordId}, {@link #clearCP52(int)} and
 * {@link #copyCP52FromCustIDNetmetering(int, int, int, int)} (+ the 12 month history that Compiere's
 * <code>pbl_cls_BillHistory</code> stub produced).
 * <p>
 * The other members of the Compiere class (Approve, Allow Edit, Reject, InsertCP52Data, DelFromCP52, ...) are not used
 * by this button and are NOT ported.
 * <p>
 * Record IDs: Compiere called <code>DB.getNextID(ctx, TABLE, null)</code>, which for these tables is the Oracle sequence
 * <code>TABLE_SEQ</code> (see D:\lesco_fixes\cp52_step2a_ids.md). Here {@link CsSequence#nextId(String)} is used
 * with the same sequences; a missing sequence raises an error (no auto-create), which rolls back the whole CP-52.
 */
public class Cp52Form extends Cp52Document {

	private static final CLogger log = CLogger.getCLogger(Cp52Form.class);

	public static final String SEQ_DETAIL = "CU_NAMECONTACTS_DETAIL_SEQ";
	public static final String SEQ_METERS = "CU_NAMECONTACTS_METERS_SEQ";
	public static final String SEQ_CONSUMPTION_HISTORY = "CP_CONSUMPTION_HISTORY_SEQ";
	public static final String SEQ_CATEGORY = "CP_CATEGORY_SEQ";
	public static final String SEQ_WAPDAEMPLOYEE = "CP_WAPDAEMPLOYEE_SEQ";
	public static final String SEQ_CURRENTMETERINFO = "CP_CURRENTMETERINFO_SEQ";
	public static final String SEQ_TOTALUNITS = "CP_TOTALUNITS_SEQ";
	public static final String SEQ_SUBSIDIES_ADJUSTEMENTS = "CP_SUBSIDIES_ADJUSTEMENTS_SEQ";
	public static final String SEQ_TRAN_PREAPPR = "CP_TRAN_PREAPPR_SEQ";
	public static final String SEQ_BUTTONS = "CP_BUTTONS_SEQ";

	/** was RecordID: the new CU_NAMECONTACTS_DETAIL_ID */
	public int recordId = 0;

	/** was m_int_UserID */
	@SuppressWarnings("unused")
	private final int userId;

	public Cp52Form(int userId) {
		this.userId = userId;
	}

	/** was DB.getNextID(ctx, TABLE, null) */
	static int nextId(String sequence) {
		return CsSequence.nextId(sequence);
	}

	/** was pvt_MakeQueryValue */
	private static String makeQueryValue(String v) {
		if (null == v || v.trim().equals(""))
			return "null";
		return "'" + v + "'";
	}

	// ======================================================================== ClearCP52

	/** was pbl_bln_ClearCP52 (same 9 deletes, same tables, same order) */
	public boolean clearCP52(int id) {
		String[] sql = {
				"delete from cu_namecontacts_detail where cu_namecontacts_detail_id=" + id,
				"delete from cu_namecontacts_meters where cu_namecontacts_detail_id=" + id,
				"delete from CP_CONSUMPTION_HISTORY where cu_namecontacts_detail_id=" + id,
				"delete from CP_CATEGORY where cu_namecontacts_detail_id=" + id,
				"delete from CP_CURRENTMETERINFO where cu_namecontacts_detail_id=" + id,
				"delete from CP_TOTALUNITS where cu_namecontacts_detail_id=" + id,
				"delete from CP_SUBSIDIES_ADJUSTEMENTS where cu_namecontacts_detail_id=" + id,
				"delete from CU_NAMECONTACTS_APPROVAL where cu_namecontacts_detail_id=" + id,
				"delete from CU_TARIFF_BUTTONS where cu_namecontacts_detail_id=" + id };
		for (String s : sql)
			if (!addToTransaction(s))
				return false;
		return true;
	}

	// ======================================================================== month history (BillHistory stub)

	/** one row of Compiere pbl_cls_MonthWiseHistory */
	private static final class MonthHistory {
		final int units;
		final double bill;
		final double payment;
		final String month;

		MonthHistory(int units, double bill, double payment, String month) {
			this.units = units;
			this.bill = bill;
			this.payment = payment;
			this.month = month;
		}
	}

	/**
	 * was pbl_cls_BillHistory.pbl_bln_setMonthWiseHistory: Compiere's query was hard-coded to
	 * <code>SELECT * FROM DUAL</code>, so none of the BH_* columns exists and every month is units 0, bill 0.0,
	 * payment 0.0 and month <b>null</b> (written as the text 'null'). Kept exactly. Returns null if the query fails.
	 * ported from decompiled Compiere.jar
	 */
	private MonthHistory[] loadMonthHistory() {
		Cp52Document doc = new Cp52Document();
		try {
			if (!doc.addNewTable("BillHistory", "SELECT * FROM DUAL  ")) {
				log.warning("History of Customer could not be loaded");
				return null;
			}
			doc.isNextRowAvailable("BillHistory");
			MonthHistory[] result = new MonthHistory[12];
			for (int i = 0; i < 12; i++) {
				int units = 0;
				double bill = 0.0;
				double payment = 0.0;
				String month = "";
				try {
					units = Integer.parseInt(doc.getData("BillHistory", "BH_Units" + (i + 1)));
				} catch (Exception e) {
				}
				try {
					bill = Double.parseDouble(doc.getData("BillHistory", "BH_BillAmnt" + (i + 1)));
				} catch (Exception e) {
				}
				try {
					payment = Double.parseDouble(doc.getData("BillHistory", "BH_Payment" + (i + 1)));
				} catch (Exception e) {
				}
				try {
					month = doc.getData("BillHistory", "BM_BillMonth" + (i + 1)); // null here, as in Compiere
				} catch (Exception e) {
				}
				result[i] = new MonthHistory(units, bill, payment, month);
			}
			return result;
		} finally {
			doc.closeTables();
		}
	}

	// ======================================================================== CopyCP52FromCustID_netmetering

	/**
	 * was pbl_bln_CopyCP52FromCustID_netmetering. Builds all INSERTs and runs them on the open transaction.
	 * Any exception (e.g. a missing sequence, NumberFormatException on an empty units query) is thrown to the caller,
	 * which rolls back everything.
	 */
	public boolean copyCP52FromCustIDNetmetering(int custId, int userId, int clientId, int orgId) throws Exception {
		int detailId = nextId(SEQ_DETAIL);
		int connectionType = 0, trfCode = 0, sccCode = 0, isCtaIdRef = 0;
		recordId = detailId;

		// ************ Customer details (+ meters)
		ArrayList<String> custDetails = Cp52CustomerDetails.loadCustomerDetails(custId, detailId);

		Cp52Document doc = new Cp52Document();
		try {
			String query = "select CUST_CONNECTIONTYPE,Trf_CODE,SCC_CODE , NVL(CUST_CTA_ID_rEF,0) AS CUST_CTA_ID_rEF      from tbl_md_customers  inner join tbl_md_tariffs on trf_id = cust_trf_id_ref inner join tbl_md_standardclasscodes  on  scc_id = cust_scc_id_ref where CUST_ID = "
					+ custId + "";
			java.sql.Statement stm = null;
			java.sql.ResultSet rs = null;
			try {
				stm = org.compiere.util.DB.createStatement();
				rs = stm.executeQuery(query);
				if (rs.next()) {
					connectionType = Integer.parseInt(rs.getString(1));
					trfCode = Integer.parseInt(rs.getString(2));
					sccCode = Integer.parseInt(rs.getString(3));
					isCtaIdRef = Integer.parseInt(rs.getString(4));
				}
			} catch (Exception e) {
				log.log(java.util.logging.Level.WARNING, query, e); // Compiere: printStackTrace, continue with the zeros
			} finally {
				org.compiere.util.DB.close(rs, stm);
			}

			// ***********  CP_CONSUMPTION_HISTORY  ********
			ArrayList<String> conHistoryQueries = new ArrayList<>();
			MonthHistory[] history = loadMonthHistory();
			if (history != null) {
				for (int i = 0; i < 12; i++) {
					int historyId = nextId(SEQ_CONSUMPTION_HISTORY);
					conHistoryQueries.add("insert into CP_CONSUMPTION_HISTORY(" + "CU_NAMECONTACTS_DETAIL_ID,"
							+ "CP_CONSUMPTION_HISTORY_ID," + "MONTH," + "UNITS," + "BILL," + "PAYMENT,"
							+ " ISACTIVE,AD_CLIENT_ID,AD_ORG_ID,CREATED,UPDATED,CREATEDBY,UPDATEDBY  " + ") values(" + detailId + ","
							+ historyId + ",'" + history[i].month + "'," + history[i].units + "," + history[i].bill + ","
							+ history[i].payment + "," + " 'Y' ," + clientId + " ," + orgId + "  ,SYSDATE ,SYSDATE , " + userId + " ,   "
							+ userId + "" + ")");
				}
			}

			// ***********  CP_CATEGORY  ********
			int categoryId = nextId(SEQ_CATEGORY);

			int kwhPeak = 0, kwhOffpeak = 0, totalCharged = 0;
			String billingMonth = "";
			String strColumns = "", strColumnsValues = "";
			String strColumns1 = "", strColumnsValues1 = "";
			int intCenter = 0;

			// hard-coded org range as in Compiere
			if (orgId >= 90001 && orgId <= 90020) {
				strColumns = " , BILLING_MONTH , NOOFMONTHS , CHECKMONTHS ";
				strColumns1 = " , ADJ_NOTE_NO ,ADJ_DATE ";
				String unitsCharged = "";

				if (trfCode == 1 || trfCode == 4) {
					String unitsBill = " SELECT CA_BILLCYC_ID_REF , CA_TOTALKWHUNITS FROM LESCOPROD.tbl_md_customeraccount WHERE CA_CUST_ID_REF = "
							+ custId + " ";
					doc.setQuery(unitsBill);
					billingMonth = doc.executeQuery(1);
					kwhOffpeak = Integer.parseInt(doc.executeQuery(2));
					totalCharged = kwhOffpeak;
				} else {
					unitsCharged = " SELECT MH_KWH_SET1, MH_KWH_SET2 ,CA_BILLCYC_ID_rEF \n" + " FROM tbl_mrhistory \n"
							+ " INNER JOIN TBL_MD_CUSTOMERACCOUNT ON CA_CUST_ID_rEF =  mh_cust_id_ref AND CA_BILLCYC_ID_rEF = mh_billcyc_id_ref \n"
							+ " WHERE  mh_cust_id_ref = " + custId + "  ";
					doc.setQuery(unitsCharged);
					kwhOffpeak = Integer.parseInt(doc.executeQuery(1));
					kwhPeak = Integer.parseInt(doc.executeQuery(2));
					billingMonth = doc.executeQuery(3);
				}

				strColumnsValues = " ," + billingMonth + " , 1,1 ";
				strColumnsValues1 = " , 'A'||AdjustNoteNmber.nextval , SYSDATE ";
				intCenter = 1;
			}

			String insertCategory = "insert into CP_CATEGORY(" + "CU_NAMECONTACTS_DETAIL_ID," + "CP_CATEGORY_ID," + "CATEGORY_LIST,"
					+ "CONNECTION_TYPE," + "TARIFF_CODE," + "SCC_CODE,"
					+ " ISACTIVE,AD_CLIENT_ID,AD_ORG_ID,CREATED,UPDATED,CREATEDBY,UPDATEDBY " + strColumns1 + "   " + ") values("
					+ detailId + "," + categoryId + ",'A'," + connectionType + "," + trfCode + "," + sccCode + "," + " 'Y' ," + clientId
					+ " ," + orgId + "  ,SYSDATE ,SYSDATE , " + userId + " ,   " + userId + "  " + strColumnsValues1 + "   " + ")";

			// ***********  CP_WAPDAEMPLOYEE  ********
			int wapdaId = nextId(SEQ_WAPDAEMPLOYEE);
			String insertWapda = "insert into CP_WAPDAEMPLOYEE(" + "CU_NAMECONTACTS_DETAIL_ID," + "CP_WAPDAEMPLOYEE_ID,"
					+ " ISACTIVE,AD_CLIENT_ID,AD_ORG_ID,CREATED,UPDATED,CREATEDBY,UPDATEDBY  " + ") values(" + detailId + "," + wapdaId
					+ "," + " 'Y' ," + clientId + " ," + orgId + "  ,SYSDATE ,SYSDATE , " + userId + " ,   " + userId + "" + ")";

			// ***********  CP_CURRENTMETERINFO  ********
			ArrayList<String> cmdQueries = new ArrayList<>();
			doc.addNewTable("tbl_md_customermeterdetails",
					"select * from tbl_md_customermeterdetails where CMD_CUST_ID_REF=" + custId + " and cmd_meterstatus>=0");
			while (doc.isNextRowAvailable("tbl_md_customermeterdetails")) {
				String meterType = doc.getData("tbl_md_customermeterdetails", "CMD_METERCATEGORY");

				String feederCol = "";
				String feederValue = "";
				String kvarhCol = "";
				String kvarhValue = "";
				String resetNoCol = "";
				String resetNoValue = "";
				String mRangeCol = "";
				String mRangeValue = "";

				if (meterType != null && meterType.equals("1")) {
					feederCol = "FEEDER,";
					feederValue = makeQueryValue(doc.getData("tbl_md_customermeterdetails", "CMD_F_ID_REF")) + ",";
					mRangeCol = "METERRANGE,";
					mRangeValue = makeQueryValue(doc.getData("tbl_md_customermeterdetails", "CMD_METERRANGE")) + ",";
				} else if (meterType != null && meterType.equals("2")) {
					kvarhCol = "KVARH_Code,";
					kvarhValue = makeQueryValue(doc.getData("tbl_md_customermeterdetails", "CMD_KVARHCODE")) + ",";
					mRangeCol = "METERRANGE,";
					mRangeValue = makeQueryValue(doc.getData("tbl_md_customermeterdetails", "CMD_METERRANGE")) + ",";
				} else if (meterType != null && meterType.equals("3")) {
					resetNoCol = "RESETNO,";
					resetNoValue = makeQueryValue(doc.getData("tbl_md_customermeterdetails", "CMD_RESETNO")) + ",";
					mRangeCol = "METERRANGE,";
					mRangeValue = makeQueryValue(doc.getData("tbl_md_customermeterdetails", "CMD_METERRANGE")) + ",";
				} else {
					log.warning("Invalid Meter Category.........................");
				}

				cmdQueries.add("insert into CP_CURRENTMETERINFO(" + "CU_NAMECONTACTS_DETAIL_ID," + "CP_CURRENTMETERINFO_ID," + "SETNO,"
						+ "METERTYPE," + feederCol + kvarhCol + resetNoCol + "METERNO," + "LOCATION," + "MANUFACTURER," + "METERCODE,"
						+ "MULTIPLYFACTOR," + mRangeCol + "CHANGEDMR," + "METERSTATUS," + "PREVIOUSMR," + "PREVIOUSCHARGED,"
						+ " ISACTIVE,AD_CLIENT_ID,AD_ORG_ID,CREATED,UPDATED,CREATEDBY,UPDATEDBY  " + " ) values(" + detailId + ","
						+ nextId(SEQ_CURRENTMETERINFO) + "," + doc.getData("tbl_md_customermeterdetails", "CMD_SETNO") + ","
						+ doc.getData("tbl_md_customermeterdetails", "CMD_METERCATEGORY") + "," + feederValue + kvarhValue + resetNoValue
						+ makeQueryValue(doc.getData("tbl_md_customermeterdetails", "CMD_METERNUMBER")) + ","
						+ makeQueryValue(doc.getData("tbl_md_customermeterdetails", "CMD_ML_ID_REF")) + ","
						+ makeQueryValue(doc.getData("tbl_md_customermeterdetails", "CMD_MANUF_ID_REF")) + ","
						+ "(select MT_METERCODE from tbl_md_metertypes where MT_ID="
						+ makeQueryValue(doc.getData("tbl_md_customermeterdetails", "CMD_MT_ID_REF")) + "),"
						+ makeQueryValue(doc.getData("tbl_md_customermeterdetails", "CMD_MULTIPLYINGFACTOR")) + "," + mRangeValue
						+ makeQueryValue(doc.getData("tbl_md_customermeterdetails", "CMD_PRESENTREADING")) + ","
						+ makeQueryValue(doc.getData("tbl_md_customermeterdetails", "CMD_METERSTATUS")) + ","
						+ makeQueryValue(doc.getData("tbl_md_customermeterdetails", "CMD_PREVIOUSREADING")) + ","
						+ makeQueryValue(doc.getData("tbl_md_customermeterdetails", "CMD_PRESENTREADING")) + "," + " 'Y' ," + clientId
						+ " ," + orgId + "  ,SYSDATE ,SYSDATE , " + userId + " ,   " + userId + "" + ")");
			}

			// ***********  CP_TOTALUNITS  ********
			int totalUnitsId = nextId(SEQ_TOTALUNITS);
			String insertTotalUnits = "insert into  CP_TOTALUNITS (" + "CU_NAMECONTACTS_DETAIL_ID," + "CP_TOTALUNITS_ID,"
					+ "UNITS_ADJUSTED_OFFPEAK_KWH," + "UNITS_ADJUSTED_OFFPEAK_KVARH," + "UNITS_ADJUSTED_OFFPEAK_MDI,"
					+ "UNITS_ADJUSTED_PEAK_KWH," + "UNITS_ADJUSTED_PEAK_KVARH," + "UNITS_ADJUSTED_PEAK_MDI," + "UNITS_CHARGED_OFFPEAK_KWH,"
					+ "UNITS_CHARGED_OFFPEAK_KVARH," + "UNITS_CHARGED_OFFPEAK_MDI," + "UNITS_CHARGED_PEAK_KWH," + "UNITS_CHARGED_PEAK_KVARH,"
					+ "UNITS_CHARGED_PEAK_MDI," + "TOTAL_UNIT_ADJUSTED," + "UNITS_CHARGED, " + "FLAG," + "CONNECTION_TYPE,"
					+ " \n TOTAL_UNIT_ADJUSTEDNM  ," + "UNITS_ADJUSTED_OFFPEAK_KWHNM	," + "UNITS_ADJUSTED_PEAK_KWHNM	 ,"
					+ "UNITS_CHARGED_OFFPEAK_KWHNM	 ," + "UNITS_CHARGED_PEAK_KWHNM	 ," + "UNITS_ADJUSTED_OFFPEAK_KVARHNM	 ,"
					+ "UNITS_ADJUSTED_OFFPEAK_MDINM	 ," + "UNITS_ADJUSTED_PEAK_KVARHNM	 ," + "UNITS_ADJUSTED_PEAK_MDINM	 ,"
					+ "UNITS_CHARGED_OFFPEAK_KVARHNM	 ," + "UNITS_CHARGED_OFFPEAK_MDINM	 ," + "UNITS_CHARGED_PEAK_KVARHNM	 ,"
					+ "UNITS_CHARGED_PEAK_MDINM	  ," + "UNITS_CHARGEDNM 	,\n  " + "IS_CTA_ID_REF ,"
					+ " ISACTIVE,AD_CLIENT_ID,AD_ORG_ID,CREATED,UPDATED," + "CREATEDBY,UPDATEDBY , SETCENTER   " + strColumns + "   "
					+ ") values(" + detailId + "," + totalUnitsId + ",0,0,0,  0  ,0,0,    " + kwhOffpeak + "  ," + "0,0,  " + kwhPeak
					+ "   ,0,0,0,  " + totalCharged + "   ,0, \n" + connectionType + ","
					+ "0,0,0,0,0,0,0,0,0,0,0,0,0,0 ,\n" + isCtaIdRef + ",  " + " 'Y' ," + clientId + " ," + orgId
					+ "  ,SYSDATE ,SYSDATE , " + userId + " ,   " + userId + "," + intCenter + " " + strColumnsValues + "   " + ")";

			// ***********  CP_SUBSIDIES_ADJUSTEMENTS  ********
			int subsidiesId = nextId(SEQ_SUBSIDIES_ADJUSTEMENTS);
			String insertSubsidies = "insert into CP_SUBSIDIES_ADJUSTEMENTS(" + "CU_NAMECONTACTS_DETAIL_ID,"
					+ "CP_SUBSIDIES_ADJUSTEMENTS_ID," + " ISACTIVE,AD_CLIENT_ID,AD_ORG_ID,CREATED,UPDATED,CREATEDBY,UPDATEDBY  " + ") values("
					+ detailId + "," + subsidiesId + "," + " 'Y' ," + clientId + " ," + orgId + "  ,SYSDATE ,SYSDATE , " + userId + " ,   "
					+ userId + "" + ")";

			// ***********  CP_TRAN_PREAPPR  ********
			int preapprId = nextId(SEQ_TRAN_PREAPPR);
			String insertPreappr = "Insert into CP_TRAN_PREAPPR (" + "CU_NAMECONTACTS_DETAIL_ID," + "CP_TRAN_PREAPPR_ID,"
					+ " ISACTIVE,AD_CLIENT_ID,AD_ORG_ID,CREATED,UPDATED,CREATEDBY,UPDATEDBY  " + ") values(" + detailId + "," + preapprId
					+ "," + " 'Y' ," + clientId + " ," + orgId + "  ,SYSDATE ,SYSDATE , " + userId + " ,   " + userId + "" + ")";

			// ***********  CP_BUTTONS  ********
			int buttonsId = nextId(SEQ_BUTTONS);
			String insertButtons = "Insert into CP_BUTTONS(" + "CU_NAMECONTACTS_DETAIL_ID," + "CP_BUTTONS_ID," + "DOCID," + "SUBMIT,"
					+ "APPROVE," + "REJECT," + "ALLOWEDIT,"
					+ " ISACTIVE,AD_CLIENT_ID,AD_ORG_ID,CREATED,UPDATED,CREATEDBY,UPDATEDBY  " + ") values(" + detailId + "," + buttonsId
					+ ",0," + "'Y','N','N','N'," + " 'Y' ," + clientId + " ," + orgId + "  ,SYSDATE ,SYSDATE , " + userId + " ,   " + userId
					+ "" + ")";

			// *************************  run everything on the transaction, stop at the first failure
			boolean inserted = true;
			if (inserted)
				inserted = addToTransaction(insertCategory);
			if (inserted)
				inserted = addToTransaction(insertWapda);
			if (inserted)
				inserted = addToTransaction(insertTotalUnits);
			if (inserted)
				inserted = addToTransaction(insertSubsidies);
			if (inserted)
				inserted = addToTransaction(insertPreappr);
			if (inserted)
				inserted = addToTransaction(insertButtons);

			for (String s : custDetails)
				if (inserted)
					inserted = addToTransaction(s);
			for (String s : conHistoryQueries)
				if (inserted)
					inserted = addToTransaction(s);
			for (String s : cmdQueries)
				if (inserted)
					inserted = addToTransaction(s);

			return inserted;
		} finally {
			doc.closeTables();
		}
	}
}
