package com.lesco.process.util.cs;

import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;

import org.compiere.util.CLogger;
import org.compiere.util.DB;
import org.compiere.util.Trx;

/**
 * Document used by the CP-52 window buttons Calculate Adjustment (1001359) and Submit (1001121).
 * <p>
 * ported from decompiled Compiere.jar: <code>org.compiere.apps.cm.pbl_cls_Document</code> (members used by
 * CP52StateManagerDataEntry) and <code>pbl_cls_DBChecks.pbl_stc_rst_executeQuery</code>. The method names are kept as in
 * Compiere so the ported button code is a mechanical copy.
 * <p>
 * Intended difference from Compiere: <b>everything</b> (table reads, DML, the Oracle function FNC_SUBMIT_CP_52,
 * FNC_GET_FPA / FNC_GET_SEGREGATED_BILL) runs on ONE iDempiere {@link Trx} connection (Compiere used a separate
 * autocommit connection for Calculate, so a failure left partial data). Any SQL error is remembered
 * ({@link #getSqlError()}); the process then rolls everything back and shows the error. Values are read as in Compiere:
 * {@link #pbl_str_getData} returns null on error / null date and formats by JDBC type; {@link #pbl_bln_executeQuery(int)}
 * returns "" when there is no row.
 */
public class Cp52TrxDocument {

	private static final CLogger log = CLogger.getCLogger(Cp52TrxDocument.class);

	private Trx trx; // only used in the owner
	private Connection con; // only used in the owner
	private Connection acCon; // separate AUTOCOMMIT connection, only used in the owner (see pbl_stc_rst_executeQueryCommitted)
	private final Cp52TrxDocument owner; // the document that owns the connection (this, or the parent)
	private final List<Statement> openStatements = new ArrayList<>();
	private String sqlError;

	private String query;
	private final Map<String, ResultSet> rsMap = new HashMap<>();
	private final Map<String, Statement> stMap = new HashMap<>();
	private final Map<String, ResultSetMetaData> mdMap = new HashMap<>();

	/** owner of a new transaction */
	public Cp52TrxDocument() {
		this.owner = this;
	}

	/** second document (was <code>new pbl_cls_Document()</code> inside Calculate) that shares the connection of the first */
	public Cp52TrxDocument(Cp52TrxDocument parent) {
		this.owner = parent.owner;
	}

	// ======================================================================== transaction

	/** was pbl_bln_StartTransaction: one Trx, auto-commit off */
	public boolean pbl_bln_StartTransaction() {
		try {
			trx = Trx.get(Trx.createTrxName("CP52BTN"), true);
			trx.start();
			con = trx.getConnection();
			if (con == null) {
				sqlError = "Could not get a database connection for the transaction";
				return false;
			}
			return true;
		} catch (Exception e) {
			log.log(Level.SEVERE, "Transaction not started", e);
			sqlError = e.getMessage();
			return false;
		}
	}

	/** the transaction connection (for helpers that run their own statement on it) */
	public Connection getConnection() {
		return owner.con;
	}

	private Connection con() throws java.sql.SQLException {
		Connection c = owner.con;
		if (c == null)
			throw new java.sql.SQLException("Transaction not started");
		return c;
	}

	private void failed(String sql, Exception e) {
		log.log(Level.SEVERE, "SQL failed: " + sql, e);
		if (owner.sqlError == null)
			owner.sqlError = (e.getMessage() == null ? e.toString() : e.getMessage()) + " [SQL: " + abbreviate(sql) + "]";
	}

	private static String abbreviate(String sql) {
		if (sql == null)
			return "";
		String s = sql.replaceAll("\\s+", " ").trim();
		return s.length() > 200 ? s.substring(0, 200) + "..." : s;
	}

	/** first SQL error of this transaction (null if none) */
	public String getSqlError() {
		return owner.sqlError;
	}

	/** was pbl_bln_CommitTransaction */
	public boolean pbl_bln_CommitTransaction() {
		if (owner.trx == null)
			return false;
		try {
			closeAll();
			boolean ok = owner.trx.commit(true);
			if (!ok && owner.sqlError == null)
				owner.sqlError = "Commit failed";
			return ok;
		} catch (Exception e) {
			log.log(Level.SEVERE, "Commit failed", e);
			if (owner.sqlError == null)
				owner.sqlError = e.getMessage();
			return false;
		} finally {
			endTrx();
		}
	}

	/** was pbl_bln_RollbackTransaction; safe at any time */
	public boolean pbl_bln_RollbackTransaction() {
		if (owner.trx == null)
			return false;
		try {
			closeAll();
			owner.trx.rollback();
			return true;
		} catch (Exception e) {
			log.log(Level.SEVERE, "Rollback failed", e);
			return false;
		} finally {
			endTrx();
		}
	}

	private void endTrx() {
		if (owner.acCon != null) {
			try {
				owner.acCon.close(); // back to the pool
			} catch (Exception e) {
				log.log(Level.WARNING, "Autocommit connection close failed", e);
			}
			owner.acCon = null;
		}
		try {
			if (owner.trx != null)
				owner.trx.close();
		} catch (Exception e) {
			log.log(Level.WARNING, "Trx close failed", e);
		}
		owner.trx = null;
		owner.con = null;
	}

	/** close every open table / statement */
	private void closeAll() {
		for (String key : new ArrayList<>(stMap.keySet()))
			pbl_vid_removeTable(key);
		for (Statement st : owner.openStatements)
			DB.close(st);
		owner.openStatements.clear();
	}

	// ======================================================================== DBChecks / function

	/**
	 * was pbl_cls_DBChecks.pbl_stc_rst_executeQuery (<code>DB.createStatement().executeQuery(sql)</code>, also used for the
	 * UPDATE / DELETE / INSERT statements of Calculate). Runs on the transaction connection. Returns the result set of a SELECT,
	 * null for DML or on error (the error is remembered, see {@link #getSqlError()}).
	 */
	public ResultSet pbl_stc_rst_executeQuery(String sql) {
		try {
			Statement st = con().createStatement(ResultSet.TYPE_SCROLL_INSENSITIVE, ResultSet.CONCUR_READ_ONLY);
			owner.openStatements.add(st);
			if (st.execute(sql))
				return st.getResultSet();
			return null;
		} catch (Exception e) {
			failed(sql, e);
			return null;
		}
	}

	/**
	 * Same as {@link #pbl_stc_rst_executeQuery} but on a SEPARATE AUTOCOMMIT connection, exactly like Compiere's
	 * pbl_cls_DBChecks (every statement committed at once). Used by Calculate Adjustment for ADJUSTMENT_HISTORY /
	 * WDI25_RELIEFDATA_ADJ and the FNC_GET_FPA query: FNC_GET_FPA runs PRAGMA AUTONOMOUS_TRANSACTION and updates the
	 * AH_FPA_* columns of the ADJUSTMENT_HISTORY row of (record, cycle), which it only sees when that row is committed.
	 * <p>
	 * Consequence (same as Compiere): these rows are committed immediately and are NOT rolled back when Calculate fails later;
	 * the next Calculate deletes them again by AH_record_id. The connection is closed with the transaction (commit / rollback).
	 * Everything read from the committed data must also be committed, so only statements on those tables go through here.
	 */
	public ResultSet pbl_stc_rst_executeQueryCommitted(String sql) {
		try {
			if (owner.acCon == null)
				owner.acCon = DB.createConnection(true, Connection.TRANSACTION_READ_COMMITTED);
			Statement st = owner.acCon.createStatement(ResultSet.TYPE_SCROLL_INSENSITIVE, ResultSet.CONCUR_READ_ONLY);
			owner.openStatements.add(st);
			if (st.execute(sql))
				return st.getResultSet();
			return null;
		} catch (Exception e) {
			failed(sql, e);
			return null;
		}
	}

	/**
	 * was pbl_str_StartTransaction_Fnc_ReturnString: <code>{ ? = call FNC(...) }</code> on the transaction connection, result as
	 * text. Compiere returned "0" on any exception (silent); here "0" is returned too but the exception text is kept in
	 * {@link #getSqlError()}.
	 */
	public String pbl_str_StartTransaction_Fnc_ReturnString(String call) {
		CallableStatement cs = null;
		try {
			cs = con().prepareCall(call);
			cs.registerOutParameter(1, java.sql.Types.VARCHAR);
			cs.executeUpdate();
			String r;
			try {
				r = cs.getString(1);
			} catch (Exception e) {
				r = "0";
			}
			return r;
		} catch (Exception e) {
			failed(call, e);
			return "0";
		} finally {
			DB.close(cs);
		}
	}

	// ======================================================================== query

	/** was prt_vid_setQuery */
	public void prt_vid_setQuery(String sql) {
		this.query = sql;
	}

	/** was pbl_bln_executeQuery(int): column of the first row as text by JDBC type; "" when no row / on error */
	public String pbl_bln_executeQuery(int col) {
		Statement st = null;
		ResultSet rs = null;
		try {
			st = con().createStatement(ResultSet.TYPE_SCROLL_INSENSITIVE, ResultSet.CONCUR_READ_ONLY);
			rs = st.executeQuery(query);
			if (!rs.next())
				return "";
			ResultSetMetaData md = rs.getMetaData();
			int type = md.getColumnType(col);
			if (type == java.sql.Types.INTEGER)
				return Integer.toString(rs.getInt(col));
			if (type == java.sql.Types.DATE || type == java.sql.Types.TIMESTAMP)
				return rs.getDate(col).toString();
			if (type == java.sql.Types.FLOAT)
				return Float.toString(rs.getFloat(col));
			if (type == java.sql.Types.DOUBLE)
				return Double.toString(rs.getDouble(col));
			if (type == java.sql.Types.NUMERIC) {
				if (rs.getDouble(col) > (double) rs.getInt(col))
					return Double.toString(rs.getDouble(col));
				return Integer.toString(rs.getInt(col));
			}
			return rs.getString(col);
		} catch (Exception e) {
			failed(query, e);
			return "";
		} finally {
			DB.close(rs, st);
		}
	}

	// ======================================================================== named tables

	/** was pbl_bln_addNewTable */
	public boolean pbl_bln_addNewTable(String name, String sql) {
		String key = name.toUpperCase();
		try {
			if (stMap.get(key) != null)
				pbl_vid_removeTable(name);
			Statement st = con().createStatement(ResultSet.TYPE_SCROLL_INSENSITIVE, ResultSet.CONCUR_READ_ONLY);
			stMap.put(key, st);
			ResultSet rs = st.executeQuery(sql);
			rsMap.put(key, rs);
			mdMap.put(key, rs.getMetaData());
			return true;
		} catch (Exception e) {
			failed(sql, e);
			return false;
		}
	}

	/** was pbl_bln_isNextRowAvailable: next row, or false (and the table is closed) when used up */
	public boolean pbl_bln_isNextRowAvailable(String name) {
		ResultSet rs = rsMap.get(name.toUpperCase());
		if (rs == null)
			return false;
		try {
			if (rs.next())
				return true;
			pbl_vid_removeTable(name);
			return false;
		} catch (Exception e) {
			failed("isNextRowAvailable " + name, e);
			return false;
		}
	}

	/** was pbl_vid_removeTable */
	public void pbl_vid_removeTable(String name) {
		String key = name.toUpperCase();
		DB.close(rsMap.remove(key), stMap.remove(key));
		mdMap.remove(key);
	}

	private int columnType(String name, String col) {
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
			return -1;
		}
	}

	/** was pbl_str_getData(table, col): null when table / column unknown, null DATE or error (as Compiere) */
	public String pbl_str_getData(String name, String col) {
		ResultSet rs = rsMap.get(name.toUpperCase());
		if (rs == null)
			return null;
		try {
			int type = columnType(name, col);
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
			return null; // Compiere: getData returns null on error (not an SQL failure of the transaction)
		}
	}
}
