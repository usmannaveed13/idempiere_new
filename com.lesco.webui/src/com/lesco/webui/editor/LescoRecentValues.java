package com.lesco.webui.editor;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.adempiere.webui.component.Combobox;
import org.adempiere.webui.editor.WTableDirEditor;
import org.compiere.model.GridField;
import org.compiere.model.MSysConfig;
import org.compiere.util.Env;
import org.zkoss.zk.ui.event.Events;
import org.zkoss.zk.ui.util.Clients;
import org.zkoss.zul.Comboitem;

/**
 * UI plan A3 (30 Dec 2026): recently used values on top of a dropdown.
 * <ul>
 * <li>The last {@link #MAX} entries a user picked in a field (same column, any window) move to the top of that dropdown, with a
 *     thin line under the last one. Entries are only MOVED, never copied, so iDempiere's own list (item count = lookup size) stays
 *     correct; the empty entry stays first.</li>
 * <li>Kept per user in the user's browser (localStorage key lescoRecent:&lt;AD_User_ID&gt;:&lt;column&gt;): no table, no DB change,
 *     survives logout and server restart; another browser / PC starts empty.</li>
 * <li>When the dropdown is drawn the browser sends the stored list once; a pick updates it at once. iDempiere may rebuild the list
 *     (refresh, record change): the order is applied again when the user enters the field.</li>
 * </ul>
 * Used by {@link LescoSearchDropdown#install} (same fields). Switch: AD_SysConfig {@value #SYSCONFIG} (no row = Y).
 */
public final class LescoRecentValues {

	public static final String SYSCONFIG = "LESCO_UI_RECENT_VALUES";
	public static final int MAX = 5;
	private static final String ON_RECENT = "onLescoRecent";
	private static final String ATTR_LIST = "lesco.recent.keys";
	private static final String LINE_STYLE = "border-bottom:1px solid #8a9bb0;";
	/**
	 * Keys can be any text (e.g. Update Type "Correction of Name/Contacts"): each key is URL-encoded before it goes into the browser,
	 * so the stored text has only [A-Za-z0-9.*_+%-] - nothing that can break the script, the quotes or the "|" separator.
	 */
	private static final int MAX_KEY_LENGTH = 200;

	private static String encode(String k) {
		return java.net.URLEncoder.encode(k, java.nio.charset.StandardCharsets.UTF_8);
	}

	private static String decode(String s) {
		try {
			return java.net.URLDecoder.decode(s, java.nio.charset.StandardCharsets.UTF_8).trim();
		} catch (IllegalArgumentException e) {
			return "";              // broken text in the browser storage: ignored
		}
	}

	private static boolean usable(String k) {
		return !k.isEmpty() && k.length() <= MAX_KEY_LENGTH && k.chars().noneMatch(Character::isISOControl);
	}

	private LescoRecentValues() {}

	public static boolean enabled() {
		return MSysConfig.getBooleanValue(SYSCONFIG, true, Env.getAD_Client_ID(Env.getCtx()));
	}

	/** browser storage key of this field for the logged-in user, or null if the field has no usable name */
	private static String storageKey(WTableDirEditor editor) {
		GridField f = editor.getGridField();
		if (f == null)
			return null;
		String col = f.getAD_Column_ID() > 0 ? String.valueOf(f.getAD_Column_ID()) : f.getColumnName();
		if (col == null || !col.matches("[A-Za-z0-9_]{1,60}"))
			return null;
		return "lescoRecent:" + Env.getAD_User_ID(Env.getCtx()) + ":" + col;
	}

	public static void install(WTableDirEditor editor) {
		Combobox cb = editor.getComponent();
		String key = storageKey(editor);
		if (cb == null || key == null)
			return;
		// browser -> server, once when the dropdown is drawn: the stored list (nothing is sent if there is none)
		cb.setWidgetListener("onBind", "try{var v=localStorage.getItem('" + key + "');if(v)zAu.send(new zk.Event(this,'"
				+ ON_RECENT + "',{v:v},{toServer:true}));}catch(e){}");
		cb.addEventListener(ON_RECENT, e -> {
			if (e.getData() instanceof Map<?, ?> m && m.get("v") != null) {
				cb.setAttribute(ATTR_LIST, parse(String.valueOf(m.get("v"))));
				apply(cb);
			}
		});
		cb.addEventListener(Events.ON_SELECT, e -> picked(editor, cb, key));   // after iDempiere's own select handling
		cb.addEventListener(Events.ON_FOCUS, e -> apply(cb));                    // list may have been rebuilt meanwhile
	}

	private static List<String> parse(String stored) {
		List<String> list = new ArrayList<>();
		for (String part : stored.split("\\|")) {
			String k = decode(part);
			if (usable(k) && !list.contains(k) && list.size() < MAX)
				list.add(k);
		}
		return list;
	}

	@SuppressWarnings("unchecked")
	private static List<String> keys(Combobox cb) {
		Object o = cb.getAttribute(ATTR_LIST);
		return o instanceof List<?> ? (List<String>) o : new ArrayList<>();
	}

	private static String key(Comboitem ci) {
		Object v = ci.getValue();
		return v == null ? "" : v.toString().trim();
	}

	/** a value was taken: it goes first in the list, the list is saved in the browser and the order applied */
	private static void picked(WTableDirEditor editor, Combobox cb, String storageKey) {
		Object v = editor.getValue();
		String k = v == null ? "" : v.toString().trim();
		if (!usable(k))
			return;
		List<String> list = new ArrayList<>(keys(cb));
		list.remove(k);
		list.add(0, k);
		while (list.size() > MAX)
			list.remove(list.size() - 1);
		cb.setAttribute(ATTR_LIST, list);
		StringBuilder stored = new StringBuilder();
		for (String s : list)
			stored.append(stored.length() == 0 ? "" : "|").append(encode(s));
		Clients.evalJavaScript("try{localStorage.setItem('" + storageKey + "','" + stored + "')}catch(e){}");
		apply(cb);
	}

	/** moves the recent entries to the top (after the empty entry) in list order; thin line under the last one */
	private static void apply(Combobox cb) {
		List<Comboitem> items = cb.getItems();
		if (items.isEmpty())
			return;
		List<String> list = keys(cb);
		int pos = items.get(0).getLabel() == null || items.get(0).getLabel().isBlank() ? 1 : 0;   // empty entry stays first
		Comboitem last = null;
		for (String k : list) {
			Comboitem found = null;
			for (Comboitem ci : cb.getItems())
				if (k.equals(key(ci)) && ci.getLabel() != null && !ci.getLabel().isBlank()) {
					found = ci;
					break;
				}
			if (found == null)
				continue;                  // not in this list (any more): skipped, nothing added
			if (pos < cb.getItemCount() && cb.getItemAtIndex(pos) != found)
				cb.insertBefore(found, cb.getItemAtIndex(pos));
			pos++;
			last = found;
		}
		for (Comboitem ci : cb.getItems()) {
			String style = ci == last ? LINE_STYLE : null;
			String now = ci.getStyle();
			if (style == null ? now != null && now.contains("border-bottom") : !style.equals(now))
				ci.setStyle(style);
		}
	}
}
