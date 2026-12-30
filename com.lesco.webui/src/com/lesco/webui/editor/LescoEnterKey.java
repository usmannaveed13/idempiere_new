package com.lesco.webui.editor;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.adempiere.webui.adwindow.ADTabpanel;
import org.adempiere.webui.component.Button;
import org.adempiere.webui.component.ComboEditorBox;
import org.adempiere.webui.component.NumberBox;
import org.adempiere.webui.editor.WButtonEditor;
import org.adempiere.webui.editor.WEditor;
import org.compiere.model.GridField;
import org.compiere.model.MSysConfig;
import org.compiere.util.Env;
import org.zkoss.zk.ui.Component;
import org.zkoss.zk.ui.Desktop;
import org.zkoss.zk.ui.Executions;
import org.zkoss.zk.ui.HtmlBasedComponent;
import org.zkoss.zk.ui.event.Events;

/**
 * UI plan B1 (30 Dec 2026): Enter runs Details / Filter.
 * <ul>
 * <li>Customer Services Panel, Customer Updates Panel, Customer Security Update Pannel: Enter in Customer ID or
 *     Reference No = a click on Details. Customer Occupant CNIC Entry Form: the same, its button is "Filter" (DETAIL_OCCUPANT).</li>
 * <li>Customer Services Queue, Customer Updates Queue, Customer Security Update Queue: Enter in Batch = a click on Filter.</li>
 * </ul>
 * The button is clicked exactly like with the mouse (same checks, same save, same process). Nothing happens when the box is empty,
 * when the typed value was refused (red error), when the value is not taken yet, or when the button is disabled or hidden.
 * In an open dropdown list the first Enter only takes the entry (ZK), the next Enter runs the button.
 * Switch: AD_SysConfig {@value #SYSCONFIG} (no row = Y); N = Enter does nothing extra (as before).
 * Fields are found by AD_Tab_ID + column name; the AD is not changed.
 */
public final class LescoEnterKey {

	public static final String SYSCONFIG = "LESCO_UI_ENTER_RUNS";
	/** desktop attribute: time of the last refused typed value (Enter right after it must not run the button) */
	private static final String REJECTED_AT = "lesco.enter.rejectedAt";
	private static final long REJECT_WINDOW_MS = 2000;

	private static final String[] PANEL = { "DETAILS", "CUSTOMERID", "REFERENCENO" };
	/** AD_Tab_ID -> { button column, trigger columns ... } */
	private static final Map<Integer, String[]> RULES = Map.of(
			1001014, PANEL,                                                   // Customer Services Panel - CS Filter
			1000869, PANEL,                                                   // Customer Updates Panel - Filter
			1003439, PANEL,                                                   // Customer Security Update Pannel - Filter
			1003305, new String[] { "DETAIL_OCCUPANT", "CUSTOMERID", "REFERENCENO" }, // Customer Occupant CNIC Entry Form
			1001055, new String[] { "FILTER", "BATCH_NO" },                   // Customer Services Queue - CSQ_Filter
			1001809, new String[] { "FILTER", "BATCH" },                      // Customer Updates Queue - Filter
			1003452, new String[] { "FILTER", "BATCH" });                     // Customer Security Update Queue - Filter SUQ

	private LescoEnterKey() {}

	/** Button column that Enter in this form field runs, or null */
	private static String buttonFor(GridField field) {
		if (field == null || field.getVO() == null)
			return null;
		String[] rule = RULES.get(field.getVO().AD_Tab_ID);
		if (rule == null)
			return null;
		for (int i = 1; i < rule.length; i++)
			if (rule[i].equalsIgnoreCase(field.getColumnName()))
				return rule[0];
		return null;
	}

	private static boolean enabled() {
		return MSysConfig.getBooleanValue(SYSCONFIG, true, Env.getAD_Client_ID(Env.getCtx()));
	}

	/** Called just before a typed value is refused (red error / "pick one" note): the Enter of the same key press does nothing */
	public static void markRejected() {
		Desktop d = Executions.getCurrent() == null ? null : Executions.getCurrent().getDesktop();
		if (d != null)
			d.setAttribute(REJECTED_AT, Long.valueOf(System.currentTimeMillis()));
	}

	private static boolean justRejected() {
		Desktop d = Executions.getCurrent() == null ? null : Executions.getCurrent().getDesktop();
		Object at = d == null ? null : d.removeAttribute(REJECTED_AT);
		return at instanceof Long t && System.currentTimeMillis() - t.longValue() < REJECT_WINDOW_MS;
	}

	/** Adds Enter handling to a form editor of one of the fields above; nothing for any other field or a grid cell */
	public static void install(WEditor editor, boolean tableEditor) {
		if (editor == null || tableEditor)
			return;
		String button = buttonFor(editor.getGridField());
		if (button == null || !enabled())
			return;
		List<Component> inputs = new ArrayList<>();
		if (editor instanceof WReferenceTypeEditor ref)
			inputs.addAll(ref.partInputs());
		else
			inputs.add(inputOf(editor.getComponent()));
		for (Component input : inputs)
			if (input != null)
				input.addEventListener(Events.ON_OK, e -> onEnter(editor, button));
	}

	/** The real input of a component (dropdown, number box or text box) */
	static Component inputOf(Component c) {
		if (c instanceof ComboEditorBox box)
			return box.getCombobox();
		if (c instanceof NumberBox nb)
			return nb.getDecimalbox();
		return c;
	}

	private static String text(Object v) {
		return v == null ? "" : v.toString().trim();
	}

	private static void onEnter(WEditor editor, String buttonColumn) {
		if (justRejected() || !editor.isReadWrite())
			return;
		GridField field = editor.getGridField();
		String shown = text(editor.getValue());
		// the box must hold a value and the window must have taken it (a refused or undone value: no run)
		if (shown.isEmpty() || field == null || !shown.equals(text(field.getValue())))
			return;
		Button btn = findButton(editor.getComponent(), field, buttonColumn);
		if (btn == null || !btn.isEnabled() || !visible(btn))
			return;
		Events.postEvent(Events.ON_CLICK, btn, null);   // after the value change; same path as a mouse click
	}

	/** The button editor of the same tab (same GridTab), searched in the tab panel that holds the field */
	private static Button findButton(Component from, GridField field, String column) {
		Component panel = null, top = from;
		for (Component c = from; c != null; c = c.getParent()) {
			top = c;
			if (panel == null && c instanceof ADTabpanel)
				panel = c;
		}
		Button b = panel == null ? null : search(panel, field, column);
		// testing pages may show the button outside the tab panel: search the whole page (same GridTab only)
		return b != null ? b : search(top, field, column);
	}

	private static Button search(Component c, GridField field, String column) {
		if (c instanceof Button b && b.getAttribute(WButtonEditor.EDITOR_ATTRIBUTE) instanceof WButtonEditor be) {
			GridField bf = be.getGridField();
			if (bf != null && column.equalsIgnoreCase(bf.getColumnName()) && bf.getGridTab() == field.getGridTab())
				return b;
		}
		for (Component child : c.getChildren()) {
			Button found = search(child, field, column);
			if (found != null)
				return found;
		}
		return null;
	}

	private static boolean visible(Component c) {
		for (Component p = c; p != null; p = p.getParent())
			if (!p.isVisible())
				return false;
		return c instanceof HtmlBasedComponent;
	}
}
