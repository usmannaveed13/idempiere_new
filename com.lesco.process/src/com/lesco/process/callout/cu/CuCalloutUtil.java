package com.lesco.process.callout.cu;

import java.math.BigDecimal;
import java.util.Map;
import java.util.logging.Level;

import org.adempiere.webui.adwindow.ADWindow;
import org.adempiere.webui.adwindow.DetailPane;
import org.adempiere.webui.adwindow.IADTabbox;
import org.adempiere.webui.adwindow.IADTabpanel;
import org.compiere.model.GridField;
import org.compiere.model.GridTab;
import org.compiere.model.GridWindow;
import org.compiere.util.CLogger;
import org.compiere.util.DisplayType;

import com.lesco.process.util.BillInstalmentWindow;
import com.lesco.process.util.cu.pbl_cls_DBChecks;

/**
 * Helpers of the Customer Updates callouts (callout/cu) for the Compiere-only APIs they used:
 * <ul>
 * <li>GridField.refreshWindow(mTab, index) -&gt; {@link #refresh(int, GridTab, String...)}: reload the tabs of the given TABLES. The CU
 * windows got new tabs after the Compiere code was written (e.g. "Bank Guarantee" at seq 80 of window 1000383), so some Compiere
 * indexes now point at a neighbour tab; the table the callout really changed is refreshed instead (documented per method).</li>
 * <li>GridWindow.getOtherTabValue(index, column) -&gt; {@link #otherTabValue(GridTab, String, String, int)}</li>
 * <li>Integer.parseInt(value.toString()) -&gt; {@link #pint(Object)} (the grid holds BigDecimal for the LESCO number types)</li>
 * <li>mTab.setValue(column, int / String) -&gt; {@link #setTyped(GridTab, String, Object)} (class the grid expects)</li>
 * <li>values concatenated into SQL -&gt; {@link #sqlVal(Object)} (text quoted with ' doubled, null -&gt; NULL)</li>
 * </ul>
 */
public final class CuCalloutUtil {

	private static final CLogger log = CLogger.getCLogger(CuCalloutUtil.class);

	private CuCalloutUtil() {
	}

	/**
	 * Compiere Integer.parseInt(o.toString()) for the values the grid holds (Integer, BigDecimal "5", String "5"). A null value throws a
	 * NullPointerException and a non number a NumberFormatException, as in Compiere, so the callers' try/catch flow stays the same.
	 */
	public static int pint(Object o) {
		if (o instanceof Number)
			return ((Number) o).intValue();
		String s = o.toString().trim(); // NPE for null as in Compiere
		try {
			return Integer.parseInt(s);
		} catch (NumberFormatException e) {
			return new BigDecimal(s).intValue(); // "5.0" from a decimal field
		}
	}

	/** Compiere Double.parseDouble(o.toString()); null throws a NullPointerException as in Compiere */
	public static double pdouble(Object o) {
		if (o instanceof Number)
			return ((Number) o).doubleValue();
		return Double.parseDouble(o.toString().trim());
	}

	/** o == null ? "" : o.toString() */
	public static String str(Object o) {
		return o == null ? "" : o.toString();
	}

	/**
	 * Value for an SQL text: null -&gt; null, numbers as they are, Yes/No as 'Y'/'N', text quoted with ' doubled (Compiere concatenated
	 * the raw value: text values without quotes failed, null text became the word 'null').
	 */
	public static String sqlVal(Object o) {
		if (o == null)
			return "null";
		if (o instanceof BigDecimal)
			return ((BigDecimal) o).toPlainString();
		if (o instanceof Number)
			return o.toString();
		if (o instanceof Boolean)
			return ((Boolean) o).booleanValue() ? "'Y'" : "'N'";
		return "'" + o.toString().replace("'", "''") + "'";
	}

	/**
	 * mTab.setValue with the value converted to the class the grid holds for the column (Integer / BigDecimal / String / Boolean). An
	 * empty text for a non-text column clears it (Compiere set "" into lookups to clear them).
	 */
	public static void setTyped(GridTab tab, String column, Object value) {
		GridField f = tab.getField(column);
		if (f == null) {
			tab.setValue(column, value); // not in the tab: same no-op / log as Compiere
			return;
		}
		Object v = value;
		if (value != null) {
			Class<?> c = DisplayType.getClass(f.getDisplayType(), true);
			if (c == String.class) // incl. UnsignedNumNew (10001689), a text type in LescoDisplayTypeFactory
				v = value instanceof BigDecimal ? ((BigDecimal) value).toPlainString() : value.toString();
			else if (value instanceof String && ((String) value).trim().length() == 0)
				v = null;
			else if (c == Integer.class)
				v = Integer.valueOf(value instanceof Number ? ((Number) value).intValue() : pint(value));
			else if (c == Boolean.class)
				v = Boolean.valueOf("Y".equals(value.toString()) || "true".equals(value.toString()));
			else if (c == BigDecimal.class || value instanceof Number)
				v = toBD(value);
		}
		tab.setValue(f, v);
	}

	private static BigDecimal toBD(Object value) {
		if (value instanceof BigDecimal)
			return (BigDecimal) value;
		if (value instanceof Double || value instanceof Float)
			return BigDecimal.valueOf(((Number) value).doubleValue());
		if (value instanceof Number)
			return BigDecimal.valueOf(((Number) value).longValue());
		return new BigDecimal(value.toString().trim());
	}

	/**
	 * Compiere GridWindow.getOtherTabValue(index, column): the current value of the tab of the given table in the same window (also when
	 * not saved yet). If that tab is not loaded the saved value is read from the table by CU_NAMECONTACTS_DETAIL_ID.
	 */
	public static Object otherTabValue(GridTab mTab, String tableName, String column, int detailId) {
		try {
			GridWindow gw = mTab.getGridWindow();
			if (gw != null) {
				for (int i = 0; i < gw.getTabCount(); i++) {
					GridTab t = gw.getTab(i);
					if (t != null && tableName.equalsIgnoreCase(t.getTableName()) && t.isOpen() && t.getRowCount() > 0)
						return t.getValue(column);
				}
			}
		} catch (Exception e) {
			log.log(Level.WARNING, "otherTabValue " + tableName + "." + column, e);
		}
		if (detailId <= 0)
			return null;
		Map<String, Object> row = pbl_cls_DBChecks
				.pbl_stc_map_firstRow("SELECT " + column + " FROM " + tableName + " WHERE CU_NAMECONTACTS_DETAIL_ID=" + detailId);
		return row == null ? null : row.get(column.toUpperCase());
	}

	/**
	 * Compiere mField.refreshWindow(mTab, index): reload every opened tab of the window whose table is one of the given tables and
	 * re-evaluate the display / read-only logic (Tab View and Consolidated View). The tab the callout runs in is skipped (its row was
	 * just saved, reloading it inside its own callout would move the editor). Must run on the UI thread (callouts do).
	 */
	public static void refresh(int windowNo, GridTab current, String... tables) {
		ADWindow window = ADWindow.get(windowNo);
		if (window == null || window.getADWindowContent() == null || tables == null || tables.length == 0)
			return;
		IADTabbox tabbox = window.getADWindowContent().getADTab();
		boolean refreshed = false;
		for (int i = 0; i < tabbox.getTabCount(); i++) {
			try {
				IADTabpanel panel = tabbox.getADTabpanel(i);
				GridTab tab = panel == null ? null : panel.getGridTab();
				if (tab == null || tab == current || !tab.isOpen() || !matches(tab.getTableName(), tables))
					continue;
				tab.dataRefreshAll(true, true);
				panel.dynamicDisplay(0);
				refreshed = true;
			} catch (Exception e) {
				log.log(Level.WARNING, "Could not refresh tab " + i, e);
			}
		}
		if (!refreshed)
			return;
		BillInstalmentWindow.shareTabContextAndDisplay(tabbox);
		try { // Consolidated View shows multi-row tabs as a static snapshot that a GridTab reload does not redraw
			for (int i = 0; i < tabbox.getTabCount(); i++) {
				IADTabpanel panel = tabbox.getADTabpanel(i);
				DetailPane detail = panel == null ? null : panel.getDetailPane();
				if (detail != null && detail.isConsolidatedMode())
					detail.activateAllConsolidatedPanels();
			}
		} catch (Exception e) {
			log.log(Level.WARNING, "Could not redraw the consolidated view", e);
		}
	}

	private static boolean matches(String tableName, String[] tables) {
		for (String t : tables)
			if (t != null && t.equalsIgnoreCase(tableName))
				return true;
		return false;
	}

	/** CU_NAMECONTACTS_DETAIL_ID of the current row, 0 when empty */
	public static int detailId(GridTab mTab) {
		Object o = mTab.getValue("CU_NAMECONTACTS_DETAIL_ID");
		if (o == null)
			return 0;
		try {
			return pint(o);
		} catch (Exception e) {
			return 0;
		}
	}

	/**
	 * Compiere mTab.getGWindow().getTab(index): the tab with this index of the same window (null when there is none). Used for
	 * getTab(0) = the header tab (first tab) of the New Connection windows.
	 */
	public static GridTab tab(GridTab mTab, int index) {
		try {
			GridWindow gw = mTab.getGridWindow();
			if (gw != null && index >= 0 && index < gw.getTabCount())
				return gw.getTab(index);
		} catch (Exception e) {
			log.log(Level.WARNING, "tab " + index, e);
		}
		return null;
	}

	/**
	 * Compiere mTab.getGWindow().getOtherTabValue(index, column) by tab INDEX (the tabs of the New Connection windows are keyed by
	 * NEWACTIVATION_ID, so {@link #otherTabValue(GridTab, String, String, int)} does not fit). null when the tab is missing or empty.
	 */
	public static Object tabValue(GridTab mTab, int index, String column) {
		GridTab t = tab(mTab, index);
		if (t == null || t.getRowCount() <= 0)
			return null;
		return t.getValue(column);
	}

	/**
	 * Re-evaluate the AD_Tab.DisplayLogic of all tabs of the window (tab visibility) - the iDempiere replacement of Compiere
	 * GridTab.dynamicDisplayTab(..). Must run on the UI thread (callouts do).
	 */
	public static void evaluateTabs(int windowNo) {
		try {
			ADWindow window = ADWindow.get(windowNo);
			if (window == null || window.getADWindowContent() == null)
				return;
			IADTabbox tabbox = window.getADWindowContent().getADTab();
			tabbox.evaluate(null);
			for (int i = 0; i < tabbox.getTabCount(); i++) {
				IADTabpanel panel = tabbox.getADTabpanel(i);
				DetailPane detail = panel == null ? null : panel.getDetailPane();
				if (detail != null && detail.isConsolidatedMode())
					detail.activateAllConsolidatedPanels();
			}
		} catch (Exception e) {
			log.log(Level.WARNING, "Could not re-evaluate the tab display logic", e);
		}
	}
}
