package com.lesco.process.callout.cu;

import static com.lesco.process.callout.cu.CuCalloutUtil.pint;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.Properties;
import java.util.logging.Level;

import org.compiere.model.CalloutEngine;
import org.compiere.model.GridField;
import org.compiere.model.GridTab;
import org.compiere.util.DB;

/**
 * Port of the Customer Updates methods of Compiere <code>org.compiere.lesco.pbl_cls_SelectTabCallouts</code>
 * (E:\lesco\pbl_cls_SelectTabCallouts.java). Not the same class as the Customer Services <code>org.compiere.cs.pbl_cls_SelectTabCallouts</code>
 * (ported as callout.cs.SelectTabCallouts). Same method names as in AD_Column.Callout:
 * <ul>
 * <li>pbl_str_callout4cACapSec, pbl_str_callout4DwnPmt, pbl_str_callout4AmntPrIntalment: cu_capitalcost of windows 1000355, 1000372,
 * 1000383 (lines 367-580)</li>
 * <li>pbl_str_hideTab1: cu_connectioninfo.CABLEOPERATOR of windows 1000372 / 1000383 (line 85)</li>
 * <li>pbl_str_RecordAddition1: CABLE_OPERATOR_DETAIL_MISC.QUALITY of window 1000372 (line 204)</li>
 * <li>buttonManager_of_FBR: FBR_PANEL_BUTTONS.ISELECTED of window 1001087 (line 676)</li>
 * </ul>
 * New Connection Activation (window 1000287): pbl_str_hideTab (newactivation.CABLEOPERATOR), pbl_str_RecordAddition
 * (CABLE_OPERATER_DETAIL.QUALITY), pbl_str_checkFixtureRepetition (CABLE_OPERATER_DETAIL.FIXTURES).
 * <p>
 * Not ported (no AD_Column of the CU windows uses them / other modules): pbl_str_isCableOperator, pbl_str_SelectCustIDFromRefNo,
 * pbl_str_callout4BGDeletion, buttonManager_of_Name_Ownership.
 * <p>
 * Differences (intended):
 * <ul>
 * <li>pbl_str_hideTab1: Compiere showed / hid the cable operator tabs with GridTab.dynamicDisplayTab (Swing only). iDempiere has no such
 * API: this needs AD_Tab.DisplayLogic on the two tabs (AD change, see the port report). The insert / delete of the rows is ported.</li>
 * <li>mField.refreshWindow(mTab, index) reloads the tabs of the tables the callout changed (see method comments).</li>
 * <li>Amounts are read with {@link CuCalloutUtil#pint(Object)} (the grid holds BigDecimal) and written as BigDecimal.</li>
 * </ul>
 */
public class pbl_cls_SelectTabCallouts extends CalloutEngine {

	/**
	 * cu_connectioninfo.CABLEOPERATOR. Ticked: one CABLE_OPERATOR_HEADER_MISC and one CABLE_OPERATOR_DETAIL_MISC row are inserted for the
	 * document (Oracle sequences cable_operater_header_id / cable_operater_detail_id, SQL as in Compiere); un-ticked: those rows are deleted.
	 * Then the cable operator tabs and the Buttons tab of window 1000372 are reloaded (Compiere: refreshWindow 9 - 13). In window 1000383
	 * these tables are no tabs: the rows are still written as in Compiere, nothing is reloaded.
	 */
	public String pbl_str_hideTab1(Properties p_ctx, int p_int_WindowNo, GridTab p_grdTab_mTab, GridField p_grdFld_mField, Object p_obj_value) {
		if (p_obj_value == null)
			return "";
		try {
			int header_id = pint(p_grdTab_mTab.getValue("CU_NAMECONTACTS_DETAIL_ID"));
			if (p_obj_value.toString().equalsIgnoreCase("true")) {
				// Compiere: p_grdTab_mTab.dynamicDisplayTab(40,9); dynamicDisplayTab(50,10) - show the tabs (AD DisplayLogic in iDempiere)
				DB.executeUpdateEx("insert into CABLE_OPERATOR_HEADER_MISC(ad_org_id,ad_client_id,created,createdby,updated,updatedby,isactive,"
						+ "cable_operater_header_id,CU_NAMECONTACTS_DETAIL_ID)values(0,0,sysdate,0,sysdate,0,'Y',cable_operater_header_id.nextval,"
						+ header_id + ")", null);
				DB.executeUpdateEx("insert into CABLE_OPERATOR_DETAIL_MISC(ad_org_id,ad_client_id,created,createdby,updated,updatedby,isactive,"
						+ "cable_operater_detail_id,CU_NAMECONTACTS_DETAIL_ID)values(0,0,sysdate,0,sysdate,0,'Y',cable_operater_detail_id.nextval,"
						+ header_id + ")", null);
			} else if (p_obj_value.toString().equalsIgnoreCase("false")) {
				// Compiere: dynamicDisplayTab(9,40); dynamicDisplayTab(10,50) - hide the tabs
				DB.executeUpdateEx("delete from CABLE_OPERATOR_HEADER_MISC where CU_NAMECONTACTS_DETAIL_ID = " + header_id + "", null);
				DB.executeUpdateEx("delete from CABLE_OPERATOR_DETAIL_MISC where CU_NAMECONTACTS_DETAIL_ID = " + header_id + "", null);
			}
		} catch (Exception e) {
			log.log(Level.WARNING, "pbl_str_hideTab1", e); // Compiere: printStackTrace, return without refresh
			return "";
		}
		CuCalloutUtil.refresh(p_int_WindowNo, p_grdTab_mTab, "CABLE_OPERATOR_HEADER_MISC", "CABLE_OPERATOR_DETAIL_MISC", "cu_misc_buttons");
		return "";
	}

	/**
	 * CABLE_OPERATOR_DETAIL_MISC.QUALITY: the row is saved; quality &gt; 0 adds and saves a new empty row of the document (the next
	 * fixture line). iDempiere: dataNew / dataSave inside the callout as in Compiere (needs a test in the real window).
	 */
	public String pbl_str_RecordAddition1(Properties p_ctx, int p_int_WindowNo, GridTab p_grdTab_mTab, GridField p_grdFld_mField,
			Object p_obj_value) {
		if (p_obj_value == null)
			return "";
		p_grdTab_mTab.dataSave(false);
		try {
			String quality = p_grdTab_mTab.getValue("QUALITY").toString();
			String header_id = p_grdTab_mTab.getValue("CU_NAMECONTACTS_DETAIL_ID").toString();
			if (pint(quality) > 0) {
				p_grdTab_mTab.dataNew(false);
				CuCalloutUtil.setTyped(p_grdTab_mTab, "CU_NAMECONTACTS_DETAIL_ID", header_id);
				p_grdTab_mTab.dataSave(false);
			}
		} catch (Exception e) {
			log.log(Level.WARNING, "pbl_str_RecordAddition1", e); // Compiere: printStackTrace
		}
		return "";
	}

	/**
	 * newactivation.CABLEOPERATOR (window 1000287, line 18). Ticked: one CABLE_OPERATER_HEADER and one CABLE_OPERATER_DETAIL row are
	 * inserted for the activation (Oracle sequences cable_operater_header_id / cable_operater_detail_id, SQL as in Compiere); un-ticked:
	 * those rows are deleted. Then the two cable operator tabs are reloaded (Compiere refreshWindow 11 / 12, by table here) and the tab
	 * display logic is evaluated again.
	 * <p>
	 * Compiere showed / hid the two tabs with GridTab.dynamicDisplayTab (Swing only). iDempiere: AD_Tab.DisplayLogic
	 * <code>@0|CABLEOPERATOR@=Y</code> on the tabs "cable_operator_header" / "cable_operator_detail" (value of the first tab, so the
	 * second newactivation tab "Buttons" cannot hide it with an older value); this callout re-evaluates it
	 * ({@link CuCalloutUtil#evaluateTabs(int)}). The DisplayLogic is an AD change for the lead (see the port report).
	 */
	public String pbl_str_hideTab(Properties p_ctx, int p_int_WindowNo, GridTab p_grdTab_mTab, GridField p_grdFld_mField, Object p_obj_value) {
		if (p_obj_value == null)
			return "";
		try {
			int header_id = pint(p_grdTab_mTab.getValue("NEWACTIVATION_ID"));
			if (p_obj_value.toString().equalsIgnoreCase("true")) {
				// Compiere: dynamicDisplayTab(40,11); dynamicDisplayTab(50,12) - show the tabs (AD DisplayLogic in iDempiere)
				DB.executeUpdateEx("insert into CABLE_OPERATER_HEADER(ad_org_id,ad_client_id,created,createdby,updated,updatedby,isactive,"
						+ "cable_operater_header_id,NEWACTIVATION_ID)values(0,0,sysdate,0,sysdate,0,'Y',cable_operater_header_id.nextval," + header_id
						+ ")", null);
				DB.executeUpdateEx("insert into CABLE_OPERATER_DETAIL(ad_org_id,ad_client_id,created,createdby,updated,updatedby,isactive,"
						+ "cable_operater_detail_id,NEWACTIVATION_ID)values(0,0,sysdate,0,sysdate,0,'Y',cable_operater_detail_id.nextval," + header_id
						+ ")", null);
			} else if (p_obj_value.toString().equalsIgnoreCase("false")) {
				// Compiere: dynamicDisplayTab(11,40); dynamicDisplayTab(12,50) - hide the tabs
				DB.executeUpdateEx("delete from CABLE_OPERATER_HEADER where NEWACTIVATION_ID = " + header_id + "", null);
				DB.executeUpdateEx("delete from CABLE_OPERATER_DETAIL where NEWACTIVATION_ID = " + header_id + "", null);
			}
		} catch (Exception e) {
			log.log(Level.WARNING, "pbl_str_hideTab", e); // Compiere: printStackTrace, return without refresh
			return "";
		}
		CuCalloutUtil.refresh(p_int_WindowNo, p_grdTab_mTab, "CABLE_OPERATER_HEADER", "CABLE_OPERATER_DETAIL");
		CuCalloutUtil.evaluateTabs(p_int_WindowNo);
		return "";
	}

	/**
	 * CABLE_OPERATER_DETAIL.QUALITY (window 1000287, line 154): the row is saved; quality &gt; 0 adds and saves a new row of the
	 * activation (the next fixture line). iDempiere: dataNew / dataSave inside the callout as in Compiere (needs a test in the real window).
	 */
	public String pbl_str_RecordAddition(Properties p_ctx, int p_int_WindowNo, GridTab p_grdTab_mTab, GridField p_grdFld_mField, Object p_obj_value) {
		if (p_obj_value == null)
			return "";
		p_grdTab_mTab.dataSave(false);
		try {
			String quality = p_grdTab_mTab.getValue("QUALITY").toString();
			String header_id = p_grdTab_mTab.getValue("NEWACTIVATION_ID").toString();
			if (pint(quality) > 0) {
				p_grdTab_mTab.dataNew(false);
				CuCalloutUtil.setTyped(p_grdTab_mTab, "NEWACTIVATION_ID", header_id);
				p_grdTab_mTab.dataSave(false);
			}
		} catch (Exception e) {
			log.log(Level.WARNING, "pbl_str_RecordAddition", e); // Compiere: printStackTrace
		}
		return "";
	}

	/**
	 * CABLE_OPERATER_DETAIL.FIXTURES (window 1000287, line 252): when more than one SAVED row of the activation has this fixture, FIXTURES
	 * and QUALITY are cleared and the error "This FIXTURES is already selected, Plz select another !" is returned (Compiere:
	 * ADialog.error). Kept as in Compiere: only saved rows are counted (the row being edited counts once it was saved by QUALITY).
	 */
	public String pbl_str_checkFixtureRepetition(Properties p_ctx, int p_int_WindowNo, GridTab p_grdTab_mTab, GridField p_grdFld_mField,
			Object p_obj_value) {
		if (p_obj_value == null)
			return "";
		PreparedStatement ps = null;
		ResultSet rs = null;
		try {
			int count = 0;
			String header_id = p_grdTab_mTab.getValue("NEWACTIVATION_ID").toString();
			String fixture = p_grdTab_mTab.getValue("FIXTURES").toString();
			String Qry = "select FIXTURES from CABLE_OPERATER_DETAIL where NEWACTIVATION_ID=" + CuCalloutUtil.sqlVal(header_id);
			ps = DB.prepareStatement(Qry, null);
			rs = ps.executeQuery();
			while (rs.next()) {
				String ins_fixture = rs.getString(1);
				if (ins_fixture != null && ins_fixture.equals(fixture))
					count++;
			}
			if (count > 1) {
				p_grdTab_mTab.setValue("FIXTURES", null);
				p_grdTab_mTab.setValue("QUALITY", null);
				return "This FIXTURES is already selected, Plz select another !";
			}
		} catch (Exception e) {
			log.log(Level.WARNING, "pbl_str_checkFixtureRepetition", e); // Compiere: printStackTrace
		} finally {
			DB.close(rs, ps);
		}
		return "";
	}

	/**
	 * cu_capitalcost.DOWNPAYMENT_CC / DOWNPAYMENT_S: a down payment that covers the whole total sets the number of instalments to 0
	 * (capital cost when CAPITALCOSTINVOLVED, security when SECURITYINVOLVED).
	 */
	public String pbl_str_callout4DwnPmt(Properties p_ctx, int p_int_WindowNo, GridTab p_grdTab_mTab, GridField p_grdFld_mField, Object p_obj_value) {
		if (p_obj_value == null)
			return "";
		Object obj = p_grdTab_mTab.getValue("CAPITALCOSTINVOLVED");
		String str_cCI = "";
		if (obj != null)
			str_cCI = obj.toString();
		if (str_cCI.equals("true")) {
			int int_vTotal = 0, int_vDwnPmt = 0;
			obj = p_grdTab_mTab.getValue("TOTAL_CC");
			if (obj != null)
				int_vTotal = pint(obj);
			obj = p_grdTab_mTab.getValue("DOWNPAYMENT_CC");
			if (obj != null)
				int_vDwnPmt = pint(obj);
			if (int_vDwnPmt >= int_vTotal)
				CuCalloutUtil.setTyped(p_grdTab_mTab, "INSTALLMENT_CC", 0);
		}
		obj = p_grdTab_mTab.getValue("SECURITYINVOLVED");
		if (obj == null)
			return ""; // Compiere: getValue(..).toString() NullPointerException
		str_cCI = obj.toString();
		if (str_cCI.equals("true")) {
			int int_vTotal = 0, int_vDwnPmt = 0;
			obj = p_grdTab_mTab.getValue("TOTAL_S");
			if (obj != null)
				int_vTotal = pint(obj);
			obj = p_grdTab_mTab.getValue("DOWNPAYMENT_S");
			if (obj != null)
				int_vDwnPmt = pint(obj);
			if (int_vDwnPmt >= int_vTotal)
				CuCalloutUtil.setTyped(p_grdTab_mTab, "INSTALLMENT_S", 0);
		}
		return "";
	}

	/**
	 * cu_capitalcost.CAPITALCOSTINVOLVED / SECURITYINVOLVED: un-ticked clears the capital cost (resp. security) fields.
	 * <p>
	 * Kept as in Compiere: the capital cost check reads DOWNPAYMENTDATE / BANKCODE, which are no columns of cu_capitalcost (always null);
	 * the clear itself uses DOWNPAYMENTDATE_CC / BANKCODE_CC.
	 */
	public String pbl_str_callout4cACapSec(Properties p_ctx, int p_int_WindowNo, GridTab p_grdTab_mTab, GridField p_grdFld_mField,
			Object p_obj_value) {
		if (p_obj_value == null)
			return "";
		Object obj = p_grdTab_mTab.getValue("CAPITALCOSTINVOLVED");
		String str_cCI = "";
		if (obj != null)
			str_cCI = obj.toString();
		if (!str_cCI.equals("true")) {
			int int_vInst = 0, int_vTotal = 0, int_vDwnPmt = 0;
			double dbl_vAPI = 0;
			obj = p_grdTab_mTab.getValue("INSTALLMENT_CC");
			if (obj != null)
				int_vInst = pint(obj);
			obj = p_grdTab_mTab.getValue("TOTAL_CC");
			if (obj != null)
				int_vTotal = pint(obj);
			obj = p_grdTab_mTab.getValue("DOWNPAYMENT_CC");
			if (obj != null)
				int_vDwnPmt = pint(obj);
			obj = p_grdTab_mTab.getValue("AMOUNTPERINSTALLMENT_CC");
			if (obj != null)
				dbl_vAPI = CuCalloutUtil.pdouble(obj);
			if (dbl_vAPI != 0 || int_vInst != 0 || int_vTotal != 0 || int_vDwnPmt != 0 || p_grdTab_mTab.getValue("DOWNPAYMENTDATE") != null
					|| p_grdTab_mTab.getValue("BANKCODE") != null) {
				CuCalloutUtil.setTyped(p_grdTab_mTab, "INSTALLMENT_CC", 0);
				CuCalloutUtil.setTyped(p_grdTab_mTab, "TOTAL_CC", 0);
				CuCalloutUtil.setTyped(p_grdTab_mTab, "DOWNPAYMENT_CC", 0);
				p_grdTab_mTab.setValue("DOWNPAYMENTDATE_CC", null);
				p_grdTab_mTab.setValue("BANKCODE_CC", null);
				CuCalloutUtil.setTyped(p_grdTab_mTab, "AMOUNTPERINSTALLMENT_CC", 0);
			}
		}
		obj = p_grdTab_mTab.getValue("SECURITYINVOLVED");
		if (obj == null)
			return ""; // Compiere: getValue(..).toString() NullPointerException
		str_cCI = obj.toString();
		if (!str_cCI.equals("true")) {
			int int_vInst = 0, int_vTotal = 0, int_vDwnPmt = 0;
			double dbl_vAPI = 0;
			obj = p_grdTab_mTab.getValue("INSTALLMENT_S");
			if (obj != null)
				int_vInst = pint(obj);
			obj = p_grdTab_mTab.getValue("TOTAL_S");
			if (obj != null)
				int_vTotal = pint(obj);
			obj = p_grdTab_mTab.getValue("DOWNPAYMENT_S");
			if (obj != null)
				int_vDwnPmt = pint(obj);
			obj = p_grdTab_mTab.getValue("AMOUNTPERINSTALLMENT_S");
			if (obj != null)
				dbl_vAPI = CuCalloutUtil.pdouble(obj);
			if (dbl_vAPI != 0 || int_vInst != 0 || int_vTotal != 0 || int_vDwnPmt != 0 || p_grdTab_mTab.getValue("DOWNPAYMENTDATE_S") != null
					|| p_grdTab_mTab.getValue("BANKCODE_S") != null) {
				CuCalloutUtil.setTyped(p_grdTab_mTab, "INSTALLMENT_S", 0);
				CuCalloutUtil.setTyped(p_grdTab_mTab, "TOTAL_S", 0);
				CuCalloutUtil.setTyped(p_grdTab_mTab, "DOWNPAYMENT_S", 0);
				p_grdTab_mTab.setValue("DOWNPAYMENTDATE_S", null);
				p_grdTab_mTab.setValue("BANKCODE_S", null);
				p_grdTab_mTab.setValue("SECURITY_MODE", null);
				CuCalloutUtil.setTyped(p_grdTab_mTab, "AMOUNTPERINSTALLMENT_S", 0);
			}
		}
		return "";
	}

	/**
	 * cu_capitalcost.TOTAL_CC / INSTALLMENT_CC / TOTAL_S / INSTALLMENT_S: AMOUNTPERINSTALLMENT = (total - down payment) / instalments
	 * (down payment capped at the total; 0 instalments -&gt; 0). Kept as in Compiere: a capital cost total of 0 ends the callout before the
	 * security part.
	 */
	public String pbl_str_callout4AmntPrIntalment(Properties p_ctx, int p_int_WindowNo, GridTab p_grdTab_mTab, GridField p_grdFld_mField,
			Object p_obj_value) {
		if (p_obj_value == null)
			return "";
		Object obj = p_grdTab_mTab.getValue("CAPITALCOSTINVOLVED");
		String str_cCI = "";
		if (obj != null)
			str_cCI = obj.toString();
		if (str_cCI.equals("true")) {
			int int_vInst = 0, int_vTotal = 0, int_vDwnPmt = 0;
			obj = p_grdTab_mTab.getValue("INSTALLMENT_CC");
			if (obj != null)
				int_vInst = pint(obj);
			obj = p_grdTab_mTab.getValue("TOTAL_CC");
			if (obj != null)
				int_vTotal = pint(obj);
			obj = p_grdTab_mTab.getValue("DOWNPAYMENT_CC");
			if (obj != null)
				int_vDwnPmt = pint(obj);
			if (int_vTotal == 0)
				return "";
			if (int_vTotal < int_vDwnPmt) {
				CuCalloutUtil.setTyped(p_grdTab_mTab, "DOWNPAYMENT_CC", int_vTotal);
				int_vDwnPmt = int_vTotal;
			}
			if (int_vInst > 0)
				CuCalloutUtil.setTyped(p_grdTab_mTab, "AMOUNTPERINSTALLMENT_CC", (double) (int_vTotal - int_vDwnPmt) / int_vInst);
			else
				CuCalloutUtil.setTyped(p_grdTab_mTab, "AMOUNTPERINSTALLMENT_CC", 0);
		}
		obj = p_grdTab_mTab.getValue("SECURITYINVOLVED");
		if (obj == null)
			return ""; // Compiere: getValue(..).toString() NullPointerException
		str_cCI = obj.toString();
		if (str_cCI.equals("true")) {
			int int_vInst = 0, int_vTotal = 0, int_vDwnPmt = 0;
			obj = p_grdTab_mTab.getValue("INSTALLMENT_S");
			if (obj != null)
				int_vInst = pint(obj);
			obj = p_grdTab_mTab.getValue("TOTAL_S");
			if (obj != null)
				int_vTotal = pint(obj);
			obj = p_grdTab_mTab.getValue("DOWNPAYMENT_S");
			if (obj != null)
				int_vDwnPmt = pint(obj);
			if (int_vTotal == 0)
				return "";
			if (int_vTotal < int_vDwnPmt) {
				CuCalloutUtil.setTyped(p_grdTab_mTab, "DOWNPAYMENT_S", int_vTotal);
				int_vDwnPmt = int_vTotal;
			}
			if (int_vInst > 0)
				CuCalloutUtil.setTyped(p_grdTab_mTab, "AMOUNTPERINSTALLMENT_S", (double) (int_vTotal - int_vDwnPmt) / int_vInst);
			else
				CuCalloutUtil.setTyped(p_grdTab_mTab, "AMOUNTPERINSTALLMENT_S", 0);
		}
		return "";
	}

	/**
	 * FBR_PANEL_BUTTONS.ISELECTED (window 1001087): the row is saved; exactly one ticked row of the document enables Submit
	 * (FBR_SUBMIT_BUTTONS.SUBMIT_FB 'Y'), none or more than one disables it ('N'). Then the Fbr Submit button tab (Compiere index 4) is
	 * reloaded so its read-only logic is evaluated again (also after an error, as in Compiere).
	 */
	public String buttonManager_of_FBR(Properties p_ctx, int p_int_WindowNo, GridTab p_grdTab_mTab, GridField p_grdFld_mField, Object p_obj_value) {
		if (p_obj_value == null)
			return "";
		p_grdTab_mTab.dataSave(true);
		int int_recID = pint(p_grdTab_mTab.getValue("CU_NAMECONTACTS_DETAIL_ID")); // Compiere: outside the try
		try {
			int int_totalSelectedRows = DB.getSQLValueEx(null,
					"SELECT COUNT(ISELECTED) as count FROM FBR_PANEL_BUTTONS WHERE  ISELECTED = 'Y' AND  CU_NAMECONTACTS_DETAIL_ID  = " + int_recID);
			if (int_totalSelectedRows < 0)
				int_totalSelectedRows = 0;
			if (int_totalSelectedRows == 0)
				DB.executeUpdateEx("UPDATE  FBR_SUBMIT_BUTTONS  SET SUBMIT_FB = 'N' WHERE CU_NAMECONTACTS_DETAIL_ID   = " + int_recID, null);
			if (int_totalSelectedRows == 1)
				DB.executeUpdateEx("UPDATE  FBR_SUBMIT_BUTTONS SET SUBMIT_FB = 'Y' WHERE CU_NAMECONTACTS_DETAIL_ID   = " + int_recID, null);
			if (int_totalSelectedRows > 1)
				DB.executeUpdateEx("UPDATE  FBR_SUBMIT_BUTTONS SET SUBMIT_FB = 'N' WHERE CU_NAMECONTACTS_DETAIL_ID   = " + int_recID, null);
		} catch (Exception e) {
			log.log(Level.WARNING, "buttonManager_of_FBR", e); // Compiere: printStackTrace
		}
		CuCalloutUtil.refresh(p_int_WindowNo, p_grdTab_mTab, "FBR_SUBMIT_BUTTONS");
		return "";
	}
}
