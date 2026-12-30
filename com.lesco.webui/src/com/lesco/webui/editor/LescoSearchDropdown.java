package com.lesco.webui.editor;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.adempiere.webui.component.AutoComplete;
import org.adempiere.webui.component.Combobox;
import org.adempiere.webui.editor.WTableDirEditor;
import org.compiere.model.GridField;
import org.compiere.model.MSysConfig;
import org.compiere.util.DisplayType;
import org.compiere.util.Env;
import org.zkoss.zk.ui.WrongValueException;
import org.zkoss.zk.ui.event.Event;
import org.zkoss.zk.ui.event.Events;
import org.zkoss.zk.ui.event.InputEvent;
import org.zkoss.zk.ui.util.Clients;
import org.zkoss.zul.Comboitem;

/**
 * UI plan A2 (29 Dec 2026): searchable dropdowns. Added on top of iDempiere's own WTableDirEditor (Table / Table Direct /
 * List fields of a form), which keeps all its behaviour (lookup, validation, zoom, value change, focus).
 * <ul>
 * <li>While the user types, the list opens and shows only the entries whose text CONTAINS the typed text (any case), or whose
 *     key is exactly the typed text. Hidden entries are skipped by the arrow keys; the list is complete again afterwards.</li>
 * <li>Enter / Tab / leaving the box: an entry with exactly that text is taken by ZK itself; otherwise the one entry with the
 *     same number ("9" = "09") or key, or the ONLY entry that contains the text, is taken.</li>
 * <li>Several entries contain the text: a short note, the filtered list stays open to pick one.</li>
 * <li>No entry contains the text: red error "... is not in the ... list. Old value kept." and the last value is shown again
 *     (before: silently undone).</li>
 * </ul>
 * Not used for: grid / table cells, fields with iDempiere's own Autocomplete flag (its AutoComplete component already filters),
 * the Reference No parts (own rules, UI 28), lists with more than {@link #MAX_ITEMS} entries.
 * Switch: AD_SysConfig {@value #SYSCONFIG} (no row = Y); N = iDempiere's normal dropdown.
 */
public final class LescoSearchDropdown {

	public static final String SYSCONFIG = "LESCO_UI_SEARCH_DROPDOWN";
	/** longer lists are not filtered (one screen update per entry would be too slow) */
	public static final int MAX_ITEMS = 2000;

	private LescoSearchDropdown() {}

	/** true if a normal form field of this kind gets the search dropdown */
	public static boolean accepts(GridField field, boolean tableEditor) {
		if (field == null || tableEditor || field.isHeading() || field.isAutocomplete() || ReferenceTypeParts.isPart(field))
			return false;
		int dt = field.getDisplayType();
		if (dt != DisplayType.TableDir && dt != DisplayType.Table && dt != DisplayType.List)
			return false;
		return MSysConfig.getBooleanValue(SYSCONFIG, true, Env.getAD_Client_ID(Env.getCtx()));
	}

	/** Adds the search behaviour to a core dropdown editor (nothing for iDempiere's AutoComplete component) */
	public static void install(WTableDirEditor editor) {
		Combobox cb = editor.getComponent();
		if (cb == null || cb instanceof AutoComplete)
			return;
		cb.setAutocomplete(false);   // no guessing of the first entry that starts with the text
		cb.setAutodrop(true);        // the (filtered) list opens while typing
		cb.addEventListener(Events.ON_CHANGING, e -> onChanging(editor, cb, e));
		cb.addEventListener(Events.ON_CHANGE, e -> onChange(editor, cb, e));
		cb.addEventListener(Events.ON_BLUR, e -> onBlur(editor, cb));
		if (LescoRecentValues.enabled())    // UI plan A3 (UI 30): recently used values on top
			LescoRecentValues.install(editor);
	}

	// ---------------------------------------------------------------- matching

	private static String text(Event e, Combobox cb) {
		String t = e instanceof InputEvent ie ? ie.getValue() : cb.getValue();
		return t == null ? "" : t.trim();
	}

	private static String label(Comboitem ci) {
		return ci.getLabel() == null ? "" : ci.getLabel().trim();
	}

	private static String key(Comboitem ci) {
		Object v = ci.getValue();
		return v == null ? "" : v.toString().trim();
	}

	private static String number(String s) {
		if (s == null || !s.matches("\\d{1,18}"))
			return null;
		return new BigInteger(s).toString();
	}

	/** entry shown while typing t (lower case): text contains t, or key is exactly t */
	private static boolean shows(Comboitem ci, String t) {
		String l = label(ci);
		return (!l.isEmpty() && l.toLowerCase().contains(t)) || key(ci).equalsIgnoreCase(t);
	}

	/** entry whose text is exactly t (any case), else the same number, else the same key */
	private static Comboitem exact(Combobox cb, String t) {
		String n = number(t);
		Comboitem byNumber = null, byKey = null;
		for (Comboitem ci : cb.getItems()) {
			String l = label(ci);
			if (!l.isEmpty() && l.equalsIgnoreCase(t))
				return ci;
			if (byNumber == null && n != null && n.equals(number(l)))
				byNumber = ci;
			if (byKey == null && !key(ci).isEmpty() && key(ci).equalsIgnoreCase(t))
				byKey = ci;
		}
		return byNumber != null ? byNumber : byKey;
	}

	private static List<Comboitem> containing(Combobox cb, String t) {
		String low = t.toLowerCase();
		List<Comboitem> list = new ArrayList<>();
		for (Comboitem ci : cb.getItems())
			if (!label(ci).isEmpty() && label(ci).toLowerCase().contains(low))
				list.add(ci);
		return list;
	}

	private static void showAll(Combobox cb) {
		for (Comboitem ci : cb.getItems())
			if (!ci.isVisible())
				ci.setVisible(true);
	}

	// ---------------------------------------------------------------- events

	private static void onChanging(WTableDirEditor editor, Combobox cb, Event e) {
		if (!editor.isReadWrite() || (e instanceof InputEvent ie && ie.isChangingBySelectBack()))
			return;                  // arrow keys in the open list
		List<Comboitem> items = cb.getItems();
		if (items.size() > MAX_ITEMS)
			return;
		String t = text(e, cb).toLowerCase();
		for (Comboitem ci : items) {
			boolean show = t.isEmpty() || shows(ci, t);
			if (ci.isVisible() != show)
				ci.setVisible(show);
		}
		if (!t.isEmpty() && !cb.isOpen())
			cb.open();
	}

	private static void onChange(WTableDirEditor editor, Combobox cb, Event e) {
		if (!editor.isReadWrite() || cb.getItemCount() > MAX_ITEMS)
			return;
		String t = text(e, cb);
		if (t.isEmpty()) {           // cleared: iDempiere's own handling
			showAll(cb);
			return;
		}
		Comboitem hit = exact(cb, t);
		if (hit != null && label(hit).equalsIgnoreCase(t)) {
			showAll(cb);             // ZK selects it itself (onSelect follows)
			return;
		}
		if (hit == null) {
			List<Comboitem> found = containing(cb, t);
			if (found.size() > 1) {
				LescoEnterKey.markRejected();    // B1: no Filter until one entry is picked
				Clients.showNotification(found.size() + " entries contain \"" + t + "\". Pick one from the list or type more.",
						"info", cb, "end_center", 3000);
				if (!cb.isOpen())
					cb.open();
				return;              // keep the filtered list
			}
			hit = found.isEmpty() ? null : found.get(0);
		}
		showAll(cb);
		if (hit != null) {
			take(editor, cb, hit);
			return;
		}
		restore(editor, cb);
		LescoEnterKey.markRejected();        // B1: no Filter with the old value
		String name = editor.getGridField() == null ? null : editor.getGridField().getHeader();
		throw new WrongValueException(cb, "\"" + t + "\" is not in the " + (name == null ? "" : name) + " list. Old value kept.");
	}

	/** leaving the box: the shown text must belong to the selected entry, and the list is complete again */
	private static void onBlur(WTableDirEditor editor, Combobox cb) {
		if (cb.getItemCount() > MAX_ITEMS)
			return;
		Comboitem sel = cb.getSelectedItem();
		String shown = cb.getValue() == null ? "" : cb.getValue().trim();
		if (editor.isReadWrite() && !shown.isEmpty() && (sel == null || !label(sel).equals(shown)))
			restore(editor, cb);
		showAll(cb);
	}

	/** takes the entry through the core editor's own select handling (value change, focus to the next field) */
	private static void take(WTableDirEditor editor, Combobox cb, Comboitem hit) {
		if (hit == cb.getSelectedItem() && Objects.equals(editor.getValue(), hit.getValue()) && label(hit).equals(
				cb.getValue() == null ? "" : cb.getValue().trim()))
			return;
		cb.setSelectedItem(hit);
		Events.sendEvent(new Event(Events.ON_SELECT, cb));
	}

	/**
	 * Shows the last value of a window field again (its model value). Other fields (process parameters) are left to
	 * iDempiere's own blur handling, which puts its last value back when the text is not an entry.
	 */
	private static void restore(WTableDirEditor editor, Combobox cb) {
		GridField f = editor.getGridField();
		if (f != null && f.getGridTab() != null)
			editor.setValue(f.getValue());
	}
}
