package com.lesco.process.process.cu;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;

import org.adempiere.exceptions.AdempiereException;
import org.compiere.process.SvrProcess;
import org.compiere.util.DB;
import org.compiere.util.Env;

import com.lesco.process.util.ProcessWindowRefresh;
import com.lesco.process.util.cs.Cp52CustomerDetails;
import com.lesco.process.util.cu.pbl_cls_OccupantDocument;

/**
 * Port of Compiere <code>org.compiere.lesco.plc_cls_CustomerOccupantEntry</code> (Compiere.jar, decompiled), button Filter
 * (AD_Process 1002441) of window 1001118 "Customer Occupant CNIC Entry Form":
 * <ul>
 * <li>OCCUPANT_NIC / DOCID of the form are cleared; Customer ID or Reference No of the filter (customers of the user's offices only)</li>
 * <li>Customer Details (CU_PANEL_DETAIL) are filled (was pbl_bln_LoadCustomerDetails(.., 2): detail only, no meters)</li>
 * <li>the occupant CNIC / CNIC code already in TBL_MD_CUSTOMERS is shown, Submit is switched on (SUBMIT = 'Y')</li>
 * <li>no customer: "Invalid Customer ID or Refference No " (Compiere: RtnError)</li>
 * </ul>
 * Other branches of the old class are not reachable on LESCO and not ported: 1000885 Reset is mapped to pbl_cls_CUPanelFilter, 1002343
 * (an older Submit with pbl_bln_submitOccupant into tbl_occupant_nic) is not on any window of these menus.
 * <p>
 * Differences to Compiere: the filter values are bind variables. iDempiere shows the occupant tab as a child tab of the filter (TabLevel 1),
 * so the CU_occupantCNIC row is created here when it is missing (Compiere: created with the filter record in the Consolidated View; id from
 * AD_Sequence "CU_occupantCNIC"), otherwise the updates of Compiere would find no row.
 */
public class CustomerOccupantEntry extends SvrProcess {

	public static final int PROCESS_FILTER = 1002441;

	private int orgId;

	@Override
	protected void prepare() {
	}

	@Override
	protected String doIt() throws Exception {
		int pid = getProcessInfo().getAD_Process_ID();
		int recID = getRecord_ID();
		orgId = Env.getAD_Org_ID(getCtx());
		if (log.isLoggable(Level.INFO))
			log.info("pid=" + pid + " CU_PANEL_FILTER_ID=" + recID + " org=" + orgId);
		if (pid != PROCESS_FILTER)
			return "";
		boolean ok;
		try {
			ok = pvt_bln_CustomerDetails(recID);
		} finally {
			ProcessWindowRefresh.refreshAllTabs(getProcessInfo()); // Compiere: pi.refreshWindow(1..3)
		}
		if (!ok)
			throw new AdempiereException("Invalid Customer ID or Refference No ");
		return "";
	}

	/** was pvt_bln_CustomerDetails */
	private boolean pvt_bln_CustomerDetails(int recID) throws Exception {
		ensureOccupantRow(recID);
		DB.executeUpdateEx("UPDATE CU_occupantCNIC SET OCCUPANT_NIC = NULL , DOCID = NULL  WHERE  CU_PANEL_FILTER_ID = ?", new Object[] { recID }, null);
		String col1 = "", col2 = "";
		PreparedStatement ps = null;
		ResultSet rs = null;
		try {
			ps = DB.prepareStatement("select customerid,referenceno from cu_panel_filter where cu_panel_filter_id = ?", null);
			ps.setInt(1, recID);
			rs = ps.executeQuery();
			if (rs.next()) {
				col1 = nvl(rs.getString(1));
				col2 = nvl(rs.getString(2));
			}
		} finally {
			DB.close(rs, ps);
		}
		StringBuilder where = new StringBuilder(" where ( cust_ou_id_ref in  (SELECT ou_id FROM tbl_md_operationunits ou  WHERE ''||ou_code like "
				+ " (SELECT REPLACE(''||ou_code,'0','_') FROM tbl_md_operationunits WHERE ou_code= ? ) ) " + " OR (cust_ou_id_ref in    "
				+ " (SELECT ou_id FROM tbl_md_operationunits ou   " + " WHERE ou_code in  " + " ( SELECT ou_code FROM tbl_md_operationunits,TBL_MD_OU_SUBSET "
				+ " WHERE ou_code like REPLACE(OUS_SUBSET,'0','_')  " + " AND OUS_OU_ID_REF = (Select ou_id FROM tbl_md_operationunits WHERE ou_code = ? "
				+ " )) ) )) and ");
		List<Object> params = new ArrayList<>();
		params.add(orgId);
		params.add(orgId);
		boolean isFirst = true, applyFilter = false;
		if (!col1.trim().equals("")) {
			where.append("CUST_ID= ? ");
			params.add(col1.trim());
			isFirst = false;
			applyFilter = true;
		}
		if (!col2.trim().equals("") && !col2.trim().equals("--")) {
			// was cls_ReferenceNo_Parser: batch-OU-consumer, an unreadable part stays 0
			String[] parts = col2.split("-", 0);
			where.append(isFirst ? "" : " and ").append(" cust_b_id_ref= ? AND cust_ou_id_ref= ? AND cust_consumerno= ? ");
			params.add(part(parts, 0));
			params.add(part(parts, 1));
			params.add(part(parts, 2));
			applyFilter = true;
		}
		DB.executeUpdateEx("delete from cu_panel_detail where cu_panel_filter_id = ?", new Object[] { recID }, null);
		if (!applyFilter) {
			log.info("Filter Data Not Selected.....");
			return false;
		}
		int custId = -1;
		try {
			ps = DB.prepareStatement("select cust_id, cust_status from tbl_md_customers " + where, null);
			for (int i = 0; i < params.size(); i++)
				ps.setObject(i + 1, params.get(i));
			rs = ps.executeQuery();
			if (rs.next())
				custId = rs.getInt(1);
		} finally {
			DB.close(rs, ps);
		}
		if (custId < 0)
			return false;
		for (String sql : Cp52CustomerDetails.loadOccupantPanelDetail(custId, recID)) {
			if (log.isLoggable(Level.FINE))
				log.fine(sql);
			DB.executeUpdateEx(sql, null);
		}
		// the occupant CNIC already in the master data (Compiere: shown only when a CNIC code is set)
		String nic = null, code = null;
		try {
			ps = DB.prepareStatement(" select NVL(cust_occupant_cnic,0) , cust_occupant_cnic_code from tbl_md_customers where cust_id = ?", null);
			ps.setInt(1, custId);
			rs = ps.executeQuery();
			if (rs.next()) {
				nic = rs.getString(1);
				code = rs.getString(2);
			}
		} finally {
			DB.close(rs, ps);
		}
		if (nic != null && !nic.equals("0") && code != null)
			DB.executeUpdateEx(" update CU_occupantCNIC set occupant_nic = ? , CNIC_CODE = ? where cu_panel_filter_id = ?",
					new Object[] { nic, code, recID }, null);
		DB.executeUpdateEx(" update CU_occupantCNIC set SUBMIT = 'Y' where cu_panel_filter_id = ?", new Object[] { recID }, null);
		return true;
	}

	/** iDempiere: the CU_occupantCNIC row of the filter (child tab); created when missing */
	private void ensureOccupantRow(int filterId) {
		if (DB.getSQLValue(null, "SELECT COUNT(*) FROM CU_occupantCNIC WHERE cu_panel_filter_id = ?", filterId) > 0)
			return;
		int id = DB.getNextID(Env.getCtx(), pbl_cls_OccupantDocument.T_OCCUPANT, null);
		if (id <= 0)
			throw new AdempiereException("No ID for CU_occupantCNIC (AD_Sequence " + pbl_cls_OccupantDocument.T_OCCUPANT + ")");
		int user = getAD_User_ID();
		// same client / org as the filter row, so the user can edit the row (a client 0 row would be a System record)
		DB.executeUpdateEx("INSERT INTO CU_occupantCNIC (cu_occupantcnic_id, cu_panel_filter_id, submit, ad_client_id, ad_org_id, isactive, created,"
				+ " createdby, updated, updatedby) SELECT ?, ?, 'N', NVL(ad_client_id,0), NVL(ad_org_id,0), 'Y', SYSDATE, ?, SYSDATE, ?"
				+ " FROM cu_panel_filter WHERE cu_panel_filter_id = ?", new Object[] { id, filterId, user, user, filterId }, null);
	}

	private static int part(String[] parts, int i) {
		try {
			return Integer.parseInt(parts[i].trim());
		} catch (Exception e) {
			return 0;
		}
	}

	private static String nvl(String s) {
		return s == null ? "" : s;
	}
}
