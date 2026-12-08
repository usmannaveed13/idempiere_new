package com.lesco.process.process.cm;

import java.sql.ResultSet;

import org.compiere.util.DB;

/**
 * The two methods of Compiere <code>org.compiere.ca.pbl_cls_DBChecks</code> (decompiled from Compiere.jar) that the MR code calls.
 */
public final class pbl_cls_DBChecks {

	private pbl_cls_DBChecks() {
	}

	/** caller reads and closes the result set (Compiere: the statement stays open until then) */
	public static ResultSet pbl_stc_rst_executeQuery(String query) {
		try {
			return DB.createStatement().executeQuery(query);
		} catch (Exception e) {
			e.printStackTrace();
			return null;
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
