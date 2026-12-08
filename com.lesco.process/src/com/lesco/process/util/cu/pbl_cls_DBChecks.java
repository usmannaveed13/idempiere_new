package com.lesco.process.util.cu;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.HashMap;
import java.util.Map;

import org.compiere.util.CLogger;
import org.compiere.util.DB;

import com.lesco.process.process.cm.pbl_cls_Document;

/**
 * The methods of Compiere <code>org.compiere.lesco.pbl_cls_DBChecks</code> (E:\lesco\pbl_cls_DBChecks.java) that the Customer Updates
 * code (Correction of Name/Contacts, Change of Feeder/Transformer) calls. Same SQL text and same return values:
 * <ul>
 * <li>getStatus / getIntFromStringValue: -2 when there is no row (the value is read as text, an empty number gives 0)</li>
 * <li>getIntFromSelectQuery: 0 when there is no row or on error</li>
 * <li>getStringFromSelectQuery: "" when there is no row</li>
 * </ul>
 * pbl_stc_rst_executeQuery (an open ResultSet the caller never closed) is replaced by {@link #pbl_stc_map_firstRow(String)}, which
 * reads the first row and closes the statement.
 */
public final class pbl_cls_DBChecks {

	private static final CLogger log = CLogger.getCLogger(pbl_cls_DBChecks.class);

	private pbl_cls_DBChecks() {
	}

	/** true if a row is found */
	public static boolean pbl_stc_bln_checkExistence(String table, String whereCol, int whereValue) {
		String sql = "SELECT * FROM " + table + " WHERE " + whereCol + "=" + whereValue;
		PreparedStatement ps = null;
		ResultSet rs = null;
		try {
			ps = DB.prepareStatement(sql, null);
			rs = ps.executeQuery();
			return rs.next();
		} catch (Exception e) {
			log.warning(sql + ": " + e);
			return false;
		} finally {
			DB.close(rs, ps);
		}
	}

	/** -2 if no row is found, else the int value */
	public static int pbl_stc_int_getStatus(String table, String col, String whereCol, int whereValue) {
		return parse("SELECT " + col + " FROM " + table + " WHERE " + whereCol + "=" + whereValue, -2);
	}

	/** -2 if no row is found, else the int value */
	public static int pbl_stc_str_getIntFromStringValue(String table, String returnCol, String whereCol, String whereValue) {
		return parse("SELECT " + returnCol + " FROM " + table + " WHERE " + whereCol + "='" + whereValue + "'", -2);
	}

	/** 0 if no row is found */
	public static int pbl_stc_str_getIntFromSelectQuery(String sql) {
		return parse(sql, 0);
	}

	/** "" if no row is found */
	public static String pbl_stc_str_getStringFromSelectQuery(String sql) {
		pbl_cls_Document doc = new pbl_cls_Document();
		doc.prt_vid_setQuery(sql);
		try {
			return doc.pbl_bln_executeQuery(1);
		} catch (Exception e) {
			return "";
		}
	}

	/**
	 * iDempiere replacement of pbl_stc_rst_executeQuery + rs.next(): the first row as COLUMN (upper case) -&gt; value, null when there is
	 * no row or on error.
	 */
	public static Map<String, Object> pbl_stc_map_firstRow(String sql) {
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
		} catch (Exception e) {
			log.warning(sql + ": " + e);
			return null;
		} finally {
			DB.close(rs, ps);
		}
	}

	/** rs.getInt of a column of a row read by {@link #pbl_stc_map_firstRow(String)} (null = 0, as getInt) */
	public static int getInt(Map<String, Object> row, String col) {
		Object o = row == null ? null : row.get(col.toUpperCase());
		return o instanceof Number ? ((Number) o).intValue() : 0;
	}

	private static int parse(String sql, int noRow) {
		pbl_cls_Document doc = new pbl_cls_Document();
		doc.prt_vid_setQuery(sql);
		try {
			return Integer.parseInt(doc.pbl_bln_executeQuery(1));
		} catch (Exception e) {
			return noRow;
		}
	}
}
