package com.lesco.process.process.cm;

import java.sql.ResultSet;
import java.sql.Statement;

import org.compiere.util.DB;

/**
 * The two methods of Compiere <code>org.compiere.ca.pbl_cls_DBChecks</code> (decompiled from Compiere.jar) that the MR code calls.
 */
public final class pbl_cls_DBChecks {

	private pbl_cls_DBChecks() {
	}

	/**
	 * First column of the first row as long (sequence NEXTVAL); 0 = no row / error.
	 * <p>
	 * iDempiere: replaces Compiere's pbl_stc_rst_executeQuery, which returned the open ResultSet of a statement nobody closed. In iDempiere
	 * all non-transaction statements of a thread share ONE connection; the garbage collector closed that connection when it cleaned up the
	 * forgotten statement, also while the caller was still reading its MR rows from it (random "Failure (Allow Edit)").
	 */
	public static long pbl_stc_lng_getLongFromSelectQuery(String query) {
		try (Statement st = DB.createStatement(); ResultSet rs = st.executeQuery(query)) {
			return rs.next() ? rs.getLong(1) : 0L;
		} catch (Exception e) {
			e.printStackTrace();
			return 0L;
		}
	}

	/**
	 * first column of the first row as int; 0 = no row / error. Only caller: pbl_cls_MCODocument, which imports the variant of
	 * <code>org.compiere.lesco.pbl_cls_DBChecks</code> (decompiled), not the one of org.compiere.ca (-1 / -2).
	 */
	public static int pbl_stc_str_getIntFromSelectQuery(String query) {
		pbl_cls_Document doc = new pbl_cls_Document();
		doc.prt_vid_setQuery(query);
		try {
			return Integer.parseInt(doc.pbl_bln_executeQuery(1));
		} catch (Exception e) {
			return 0;
		}
	}
}
