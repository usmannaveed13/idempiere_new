package com.lesco.process.util;

import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Vector;
import java.util.logging.Level;

import org.compiere.util.CLogger;
import org.compiere.util.DB;

/**
 * Port of the Compiere helpers org.compiere.cs.pbl_cls_Filter / pbl_cls_CSFilter, restricted to the
 * parts used by the Customer Services Panel Details and Reset buttons:
 * <ul>
 * <li>{@link #executeSelectQuery(String)} runs a SELECT and builds one
 * <code>( cols ) values( vals )</code> insert fragment per row (kept in {@link #colVal})</li>
 * <li>{@link #executePopulateQuery(String, String, String)} inserts those fragments into a table</li>
 * </ul>
 * The generated fragment layout is unchanged, because the caller parses it. Differences: statements are
 * closed, string values are quote-escaped, and SQL NULL stays NULL (Compiere wrote the text 'null').
 */
public class CsFilter {

	private static final CLogger log = CLogger.getCLogger(CsFilter.class);

	/** was g_vtr_colval: one "( cols) values(vals)" fragment per selected row */
	public Vector<String> colVal = new Vector<>();

	private final HashMap<String, String> selectedData = new HashMap<>();
	private int clientId;
	private int orgId;
	private int userId;

	/** was setCompiereConstants */
	public void setConstants(int clientId, int orgId, int userId) {
		this.clientId = clientId;
		this.orgId = orgId;
		this.userId = userId;
	}

	/** was executeSelectQuery: returns the selected data of the last row, or null when no row / error */
	public HashMap<String, String> executeSelectQuery(String sql) {
		log.fine("executeSelectQuery " + sql);
		colVal = new Vector<>();
		Statement st = null;
		ResultSet rs = null;
		try {
			st = DB.createStatement();
			rs = st.executeQuery(sql);
			ResultSetMetaData md = rs.getMetaData();
			int cols = md.getColumnCount();
			boolean inserting = false;
			while (rs.next()) {
				inserting = true;
				StringBuilder names = new StringBuilder("ad_org_id,ad_client_id,createdby,updatedby,created,updated,isactive,");
				StringBuilder values = new StringBuilder(orgId + "," + clientId + "," + userId + "," + userId + ",sysdate,sysdate,'Y',");
				for (int j = 1; j <= cols; j++) {
					if (j > 1) {
						names.append(',');
						values.append(',');
					}
					String name = md.getColumnName(j);
					String type = md.getColumnTypeName(j);
					String str = rs.getString(j);
					selectedData.put(name, str);
					names.append(name);
					if (type.equalsIgnoreCase("NUMBER")) {
						values.append(str == null ? "null" : str);
					} else if (type.equalsIgnoreCase("DATE")) {
						java.sql.Date date = rs.getDate(j);
						values.append(date == null ? "null" : "to_date('" + date + "','yyyy,mm,dd')");
					} else {
						values.append(str == null ? "null" : "'" + str.replace("'", "''") + "'");
					}
				}
				colVal.addElement("( " + names + ") values(" + values + ")");
			}
			if (!inserting)
				return null;
		} catch (SQLException e) {
			log.log(Level.SEVERE, sql, e);
			return null;
		} finally {
			DB.close(rs, st);
		}
		return selectedData;
	}

	/**
	 * was executePopulateQuery(table, keyColumn, keyValue): delete the rows of this org for the key, insert the
	 * collected fragments, then stamp client/org/user/dates on the inserted rows.
	 */
	public void executePopulateQuery(String table, String keyColumn, String keyValue) {
		try {
			execute("delete from " + table + " where " + keyColumn + " = " + keyValue + " and ad_org_id = " + orgId);
			for (String fragment : colVal) {
				execute("insert into " + table + fragment);
				execute("update " + table + " set ad_org_id=" + orgId + ",ad_client_id=" + clientId + ",createdby=" + userId
						+ ",updatedby=" + userId + ",created=sysdate,updated=sysdate,isactive='Y' where " + keyColumn + " = " + keyValue);
			}
		} catch (SQLException e) {
			log.log(Level.SEVERE, "executePopulateQuery " + table, e);
		}
	}

	private static void execute(String sql) throws SQLException {
		log.fine(sql);
		Statement st = null;
		try {
			st = DB.createStatement();
			st.executeUpdate(sql);
		} finally {
			DB.close(st);
		}
	}
}
