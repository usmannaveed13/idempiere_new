package com.lesco.process.util;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.compiere.util.DB;

/**
 * Minimal port of the Compiere helper org.compiere.apps.cm.pbl_cls_Document, restricted to the
 * methods used by SelectTabCallouts. The original source was NOT available, so behaviour was
 * inferred from the call sites:
 * <ul>
 * <li>{@link #setQuery(String)} stores the current SQL</li>
 * <li>{@link #executeQuery(int)} runs the SQL and returns column N of the first row as String</li>
 * <li>{@link #executeQuery()} runs the SQL as DML (update/insert/delete)</li>
 * <li>{@link #addNewTable(String, String)} runs a SELECT and keeps it under a name</li>
 * <li>{@link #isNextRowAvailable(String)} / {@link #getData(String, String)} iterate it</li>
 * </ul>
 * Statements run on the default (null) transaction like DB.createStatement() did in Compiere.
 */
public class PblDocument {

	private String query;
	private final Map<String, ResultSet> tables = new HashMap<>();
	private final Map<String, Statement> statements = new HashMap<>();

	/** was prt_vid_setQuery */
	public void setQuery(String sql) {
		this.query = sql;
	}

	/** was pbl_bln_executeQuery(int): first row, given column, as String ("" when no row / null) */
	public String executeQuery(int column) {
		Statement st = null;
		try {
			st = DB.createStatement();
			ResultSet rs = st.executeQuery(query);
			String result = "";
			if (rs.next()) {
				String v = rs.getString(column);
				result = v == null ? "" : v;
			}
			rs.close();
			return result;
		} catch (SQLException e) {
			throw new RuntimeException(e);
		} finally {
			DB.close(null, st);
		}
	}

	/** was pbl_bln_executeQuery(): run the stored SQL as DML */
	public boolean executeQuery() {
		Statement st = null;
		try {
			st = DB.createStatement();
			st.execute(query);
			return true;
		} catch (SQLException e) {
			throw new RuntimeException(e);
		} finally {
			DB.close(null, st);
		}
	}


	/** was pbl_bln_executeQuery(int, ArrayList): bind variables, first row, given column as String ("" when no row / null) */
	public String executeQuery(int column, List<Object> params) {
		PreparedStatement ps = null;
		ResultSet rs = null;
		try {
			ps = DB.prepareStatement(query, null);
			bind(ps, params);
			rs = ps.executeQuery();
			String result = "";
			if (rs.next()) {
				String v = rs.getString(column);
				result = v == null ? "" : v;
			}
			return result;
		} catch (SQLException e) {
			throw new RuntimeException(e);
		} finally {
			DB.close(rs, ps);
		}
	}

	/** was pbl_bln_executeQuery(ArrayList): run the stored SQL as DML with bind variables */
	public boolean executeQuery(List<Object> params) {
		PreparedStatement ps = null;
		try {
			ps = DB.prepareStatement(query, null);
			bind(ps, params);
			ps.executeUpdate();
			return true;
		} catch (SQLException e) {
			throw new RuntimeException(e);
		} finally {
			DB.close(ps);
		}
	}

	private static void bind(PreparedStatement ps, List<Object> params) throws SQLException {
		if (params == null)
			return;
		for (int i = 0; i < params.size(); i++)
			ps.setObject(i + 1, params.get(i));
	}

	/** was pbl_bln_addNewTable */
	public boolean addNewTable(String name, String sql) {
		close(name);
		try {
			Statement st = DB.createStatement();
			statements.put(name, st);
			tables.put(name, st.executeQuery(sql));
			return true;
		} catch (SQLException e) {
			throw new RuntimeException(e);
		}
	}

	/** was pbl_bln_isNextRowAvailable */
	public boolean isNextRowAvailable(String name) {
		ResultSet rs = tables.get(name);
		if (rs == null)
			return false;
		try {
			return rs.next();
		} catch (SQLException e) {
			throw new RuntimeException(e);
		}
	}

	/** was pbl_str_getData: column value of the current row as String ("" when null) */
	public String getData(String name, String column) {
		ResultSet rs = tables.get(name);
		if (rs == null)
			return "";
		try {
			String v = rs.getString(column);
			return v == null ? "" : v;
		} catch (SQLException e) {
			throw new RuntimeException(e);
		}
	}

	private void close(String name) {
		DB.close(tables.remove(name), statements.remove(name));
	}
}
