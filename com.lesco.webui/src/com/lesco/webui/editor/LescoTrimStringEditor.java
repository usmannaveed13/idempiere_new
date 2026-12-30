package com.lesco.webui.editor;

import java.util.regex.Pattern;

import org.adempiere.webui.editor.IEditorConfiguration;
import org.adempiere.webui.editor.WStringEditor;
import org.compiere.model.GridField;
import org.compiere.model.MSysConfig;
import org.compiere.util.Env;
import org.zkoss.zk.ui.event.Event;
import org.zkoss.zk.ui.event.Events;

/**
 * UI 32 (30 Dec 2026): Customer ID search boxes drop spaces before and after the value, as in Compiere.
 * A typed or pasted " 11425681 " (also a tab, a line break, a non-breaking space or an invisible character from Excel /
 * WhatsApp) becomes "11425681" in the box and in the saved value. Spaces inside the value are kept.
 * In the browser (CLIENT_JS, one document listener for all marked boxes) the paste itself is cleaned and a space cannot be typed at the start / end; the server cleans the
 * value once more on change (safety net, e.g. for text dropped into the box).
 * Used for the typeable Customer ID boxes (NumString column CUSTOMERID / CUSTOMERNO): Customer Services Panel, Customer Updates
 * Panel, Customer Security Update Pannel, Customer Occupant CNIC Entry Form, Finalized Customer Service Transactions,
 * Finalized Customer Updates (also on the testing pages).
 * Switch: AD_SysConfig {@value #SYSCONFIG} (no row = Y); N = iDempiere's normal text box (value kept as typed).
 */
public class LescoTrimStringEditor extends WStringEditor {

	public static final String SYSCONFIG = "LESCO_UI_TRIM_CUSTOMERID";
	private static final Pattern EDGES = Pattern.compile("^[\\s\\u00A0\\u2007\\u202F\\u200B\\uFEFF]+|[\\s\\u00A0\\u2007\\u202F\\u200B\\uFEFF]+$");

	/** true for a Customer ID box of a form that gets the trim */
	public static boolean accepts(GridField field, boolean tableEditor) {
		if (field == null || tableEditor)
			return false;
		String c = field.getColumnName();
		if (!"CUSTOMERID".equalsIgnoreCase(c) && !"CUSTOMERNO".equalsIgnoreCase(c))
			return false;
		return MSysConfig.getBooleanValue(SYSCONFIG, true, Env.getAD_Client_ID(Env.getCtx()));
	}

	/**
	 * Browser, as in Compiere: a paste puts the text in WITHOUT the spaces before / after it (at once, no Enter or Tab needed),
	 * and the space key does nothing at the start or the end of the box. Spaces inside the value are still possible.
	 */
	/** DOM attribute that marks the input of such a box */
	private static final String MARK = "data-lesco-trim";
	/**
	 * Installed ONCE per browser page, listens on the whole document (capture phase, before ZK) and acts only on inputs that
	 * carry {@link #MARK}: so it does not depend on when ZK draws or redraws the box.
	 */
	private static final String CLIENT_JS = "(function(){if(window.lescoTrimOn)return;window.lescoTrimOn=1;"
			+ "var E=/^[\\s\\u00A0\\u2007\\u202F\\u200B\\uFEFF]+|[\\s\\u00A0\\u2007\\u202F\\u200B\\uFEFF]+$/g;"
			+ "function box(e){var n=e.target;return n&&n.getAttribute&&n.getAttribute('" + MARK + "')==='1'&&!n.readOnly&&!n.disabled?n:null;}"
			+ "document.addEventListener('paste',function(e){var n=box(e);if(!n)return;var d=e.clipboardData||window.clipboardData;"
			+ "if(!d)return;var t=d.getData('text');if(t==null)return;var c=t.replace(E,'');if(c===t)return;e.preventDefault();"
			+ "var s=n.selectionStart,f=n.selectionEnd,v=n.value,nv=v.substring(0,s)+c+v.substring(f);"
			+ "if(n.maxLength>0&&nv.length>n.maxLength)nv=nv.substring(0,n.maxLength);n.value=nv;"
			+ "var p=Math.min(s+c.length,nv.length);n.setSelectionRange(p,p);},true);"
			+ "document.addEventListener('keydown',function(e){var n=box(e);if(!n||e.key!==' ')return;"
			+ "if(n.selectionStart===0||n.selectionEnd===n.value.length)e.preventDefault();},true);})();";

	public LescoTrimStringEditor(GridField gridField, boolean tableEditor, IEditorConfiguration editorConfiguration) {
		super(gridField, tableEditor, editorConfiguration);
		getComponent().setClientAttribute(MARK, "1");    // on the <input> itself (a Textbox's DOM is the input)
		installClientJs();
		// a new browser page (F5 / new login) gets the script again when the box is shown
		getComponent().addCallback(org.zkoss.zk.ui.sys.ComponentCtrl.AFTER_PAGE_ATTACHED, t -> installClientJs());
	}

	private static void installClientJs() {
		if (org.zkoss.zk.ui.Executions.getCurrent() != null)
			org.zkoss.zk.ui.util.Clients.evalJavaScript(CLIENT_JS);
	}

	static String trim(String s) {
		return s == null ? null : EDGES.matcher(s).replaceAll("");
	}

	@Override
	public void onEvent(Event event) {
		// clean the box first; iDempiere's own handling then takes the clean value (and shows it)
		if (Events.ON_CHANGE.equals(event.getName()) || Events.ON_OK.equals(event.getName())) {
			String shown = getComponent().getValue();
			String clean = trim(shown);
			if (shown != null && !shown.equals(clean))
				getComponent().setValue(clean);
		}
		super.onEvent(event);
	}
}
