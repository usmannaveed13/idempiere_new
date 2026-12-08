package com.lesco.process.util.cs;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Level;

import org.compiere.util.CLogger;
import org.compiere.util.DB;
import org.compiere.util.Trx;

/**
 * Compiere <code>org.compiere.apps.cm.pbl_cls_Document</code> behaviour needed by CP-52, plus
 * <code>org.compiere.lesco.pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery</code>.
 * <p>
 * ported from decompiled Compiere.jar (only the members CP-52 uses). Kept as in Compiere:
 * <ul>
 * <li>SQL errors on reads are swallowed ({@link #executeQuery(int)} returns "", {@link #addNewTable} returns false)</li>
 * <li>{@link #getData} returns <b>null</b> on a missing column / null date / error, and formats by JDBC type</li>
 * <li>{@link #isNextRowAvailable} closes the table when the rows are used up</li>
 * </ul>
 * Difference (needed for the all-or-nothing rule): the write side runs on ONE iDempiere {@link Trx} instead of a
 * private autocommit-off connection. {@link #addToTransaction} remembers the failing SQL error in {@link #getLastError()}
 * so the user can be told why the whole CP-52 was rolled back. Nothing is ever committed unless every statement worked.
 * <p>
 * This class is separate from {@link com.lesco.process.util.PblDocument} on purpose (that one is used by Approve /
 * Allow Edit / Submit and has different error behaviour).
 */
public class Cp52Document {

	private static final CLogger log = CLogger.getCLogger(Cp52Document.class);

	// ---- read side (tables) ----
	private String query;
	private final Map<String, ResultSet> rsMap = new HashMap<>();
	private final Map<String, Statement> stMap = new HashMap<>();
	private final Map<String, ResultSetMetaData> mdMap = new HashMap<>();

	// ---- write side (one transaction) ----
	private Trx trx;
	private Connection con;
	private Statement stm;
	private String lastError;

	// ======================================================================== DBChecks

	/** was pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery: first column of first row as int, 0 on any problem */
	public static int getIntFromSelectQuery(String sql) {
		Cp52Document doc = new Cp52Document();
		doc.setQuery(sql);
		try {
			return Integer.parseInt(doc.executeQuery(1));
		} catch (Exception e) {
			return 0;
		}
	}

	// ======================================================================== query

	/** was prt_vid_setQuery */
	public void setQuery(String sql) {
		this.query = sql;
		log.fine("query = " + sql);
	}

	/** was pbl_bln_executeQuery(int): column of the first row as text by JDBC type; "" when no row or on error */
	public String executeQuery(int col) {
		Statement st = null;
		ResultSet rs = null;
		try {
			st = DB.createStatement();
			rs = st.executeQuery(query);
			if (!rs.next()) {
				log.fine("No row selected against query: " + query);
				return "";
			}
			ResultSetMetaData md = rs.getMetaData();
			int type = md.getColumnType(col);
			String result;
			if (type == java.sql.Types.INTEGER) {
				result = Integer.toString(rs.getInt(col));
			} else if (type == java.sql.Types.DATE || type == java.sql.Types.TIMESTAMP) {
				result = rs.getDate(col).toString();
			} else if (type == java.sql.Types.FLOAT) {
				result = Float.toString(rs.getFloat(col));
			} else if (type == java.sql.Types.DOUBLE) {
				result = Double.toString(rs.getDouble(col));
			} else if (type == java.sql.Types.NUMERIC) {
				if (rs.getDouble(col) > (double) rs.getInt(col))
					result = Double.toString(rs.getDouble(col));
				else
					result = Integer.toString(rs.getInt(col));
			} else {
				result = rs.getString(col);
			}
			return result;
		} catch (Exception e) {
			log.log(Level.WARNING, "Error in executeQuery: " + query, e);
			return "";
		} finally {
			DB.close(rs, st);
		}
	}

	// ======================================================================== named tables

	/** was pbl_bln_addNewTable: run a SELECT and keep the open result set under a name */
	public boolean addNewTable(String name, String sql) {
		String key = name.toUpperCase();
		try {
			if (stMap.get(key) != null)
				removeTable(name);
			Statement st = DB.createStatement();
			stMap.put(key, st);
			ResultSet rs = st.executeQuery(sql);
			rsMap.put(key, rs);
			mdMap.put(key, rs.getMetaData());
			return true;
		} catch (Exception e) {
			log.log(Level.WARNING, "Error in addNewTable " + name + ": " + sql, e);
			return false;
		}
	}

	/** was pbl_bln_isNextRowAvailable: next row, or false (and the table is closed) when used up */
	public boolean isNextRowAvailable(String name) {
		ResultSet rs = rsMap.get(name.toUpperCase());
		if (rs == null)
			return false;
		try {
			if (rs.next())
				return true;
			removeTable(name);
			return false;
		} catch (Exception e) {
			log.log(Level.WARNING, "Error in isNextRowAvailable " + name, e);
			return false;
		}
	}

	/** was pbl_vid_removeTable */
	public void removeTable(String name) {
		String key = name.toUpperCase();
		DB.close(rsMap.remove(key), stMap.remove(key));
		mdMap.remove(key);
	}

	/** close every table still open (Compiere left them to the garbage collector) */
	public void closeTables() {
		for (String key : new java.util.ArrayList<>(stMap.keySet()))
			removeTable(key);
	}

	/** was pbl_int_getColumnType(table, colName): JDBC type, -1 when unknown */
	private int getColumnType(String name, String col) {
		ResultSetMetaData md = mdMap.get(name.toUpperCase());
		if (md == null)
			return -1;
		try {
			int count = md.getColumnCount();
			for (int i = 1; i <= count; i++)
				if (col.equalsIgnoreCase(md.getColumnName(i)))
					return md.getColumnType(i);
			return -1;
		} catch (Exception e) {
			log.log(Level.WARNING, "Error in getColumnType", e);
			return -1;
		}
	}

	/**
	 * was pbl_str_getData(table, col): current row, formatted by JDBC type. Returns null when the table is unknown,
	 * the column does not exist, the value is a null DATE, or on any error (same as Compiere).
	 */
	public String getData(String name, String col) {
		ResultSet rs = rsMap.get(name.toUpperCase());
		if (rs == null)
			return null;
		try {
			int type = getColumnType(name, col);
			if (type == java.sql.Types.INTEGER)
				return Integer.toString(rs.getInt(col));
			if (type == java.sql.Types.DATE || type == java.sql.Types.TIMESTAMP)
				return rs.getDate(col).toString();
			if (type == java.sql.Types.FLOAT)
				return Float.toString(rs.getFloat(col));
			if (type == java.sql.Types.DOUBLE)
				return Double.toString(rs.getDouble(col));
			if (type == java.sql.Types.NUMERIC) {
				if (Math.abs(rs.getDouble(col)) > (double) Math.abs(rs.getInt(col)))
					return Double.toString(rs.getDouble(col));
				return Integer.toString(rs.getInt(col));
			}
			return rs.getString(col);
		} catch (Exception e) {
			return null;
		}
	}

	// ======================================================================== transaction

	/** was pbl_bln_StartTransaction: own connection, auto-commit off. Here: one iDempiere Trx. */
	public boolean startTransaction() {
		try {
			trx = Trx.get(Trx.createTrxName("CP52"), true);
			con = trx.getConnection();
			if (con == null) {
				lastError = "Could not get a database connection for the transaction";
				return false;
			}
			stm = con.createStatement();
			return true;
		} catch (Exception e) {
			log.log(Level.SEVERE, "Transaction not started", e);
			lastError = e.getMessage();
			return false;
		}
	}

	/** was pbl_bln_AddToTransaction: run one INSERT/DELETE on the transaction connection, false on any error */
	public boolean addToTransaction(String sql) {
		log.fine("addToTransaction: " + sql);
		if (sql == null || sql.trim().equals("")) {
			lastError = "Empty SQL statement";
			return false;
		}
		if (con == null || stm == null) {
			lastError = "Transaction not started";
			return false;
		}
		try {
			stm.executeUpdate(sql);
			return true;
		} catch (SQLException e) {
			log.log(Level.SEVERE, "Transaction statement failed: " + sql, e);
			lastError = e.getMessage();
			return false;
		}
	}

	/** was pbl_bln_CommitTransaction */
	public boolean commitTransaction() {
		if (trx == null)
			return false;
		try {
			closeStatement();
			boolean ok = trx.commit(true);
			if (!ok)
				lastError = "Commit failed";
			return ok;
		} catch (Exception e) {
			log.log(Level.SEVERE, "Commit failed", e);
			lastError = e.getMessage();
			return false;
		} finally {
			endTrx();
		}
	}

	/** was pbl_bln_RollbackTransaction. Safe to call at any time, also when nothing was started. */
	public void rollbackTransaction() {
		if (trx == null)
			return;
		try {
			closeStatement();
			trx.rollback();
		} catch (Exception e) {
			log.log(Level.SEVERE, "Rollback failed", e);
		} finally {
			endTrx();
		}
	}

	/** error text of the last failed statement / commit (null if none) */
	public String getLastError() {
		return lastError;
	}

	private void closeStatement() {
		DB.close(stm);
		stm = null;
	}

	private void endTrx() {
		try {
			if (trx != null)
				trx.close();
		} catch (Exception e) {
			log.log(Level.WARNING, "Trx close failed", e);
		}
		trx = null;
		con = null;
	}
}
