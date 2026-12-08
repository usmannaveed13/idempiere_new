package com.lesco.process.util.cs;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

import org.compiere.util.DB;

/**
 * ported from decompiled Compiere.jar: org.compiere.acl.Pbl_cls_AccessControl.pbl_bln_isUserCanAccessCust (SQL unchanged).
 * The Compiere method took the ProcessInfo only for <code>pi.getAD_Org_ID()</code>, here the org is passed in.
 * Runs on the transaction connection of the CP-52 button; any error returns false (as in Compiere).
 */
public final class Cp52AccessControl {

	private Cp52AccessControl() {
	}

	public static boolean pbl_bln_isUserCanAccessCust(Connection con, int orgId, String str_Cust_ID) {
		int int_Cust_ID;
		try {
			int_Cust_ID = Integer.parseInt(str_Cust_ID);
		} catch (Exception e) {
			e.printStackTrace();
			return false;
		}
		Statement stm = null;
		ResultSet rs = null;
		try {
			String str_query = "Select * from tbl_md_customers  where cust_id = " + int_Cust_ID + " and ( cust_ou_id_ref in "
					+ " (SELECT ou_id FROM tbl_md_operationunits ou " + " WHERE ''||ou_code like "
					+ " (SELECT REPLACE(''||ou_code,'0','_') FROM tbl_md_operationunits WHERE ou_code=" + orgId + ") ) "
					+ " OR (cust_ou_id_ref in    " + " (SELECT ou_id FROM tbl_md_operationunits ou   " + " WHERE ou_code in  "
					+ " ( SELECT ou_code FROM tbl_md_operationunits,TBL_MD_OU_SUBSET "
					+ " WHERE ou_code like REPLACE(OUS_SUBSET,'0','_')  "
					+ " AND OUS_OU_ID_REF = (Select ou_id FROM tbl_md_operationunits WHERE ou_code =  " + orgId + " )) ) ))";
			stm = con.createStatement();
			rs = stm.executeQuery(str_query);
			return rs.next();
		} catch (Exception e) {
			e.printStackTrace();
			return false;
		} finally {
			DB.close(rs, stm);
		}
	}
}
