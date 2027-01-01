package com.lesco.webui.editor;

import java.util.Set;

import org.adempiere.webui.editor.IEditorConfiguration;
import org.adempiere.webui.editor.WStringEditor;
import org.compiere.model.GridField;
import org.compiere.model.MSysConfig;
import org.compiere.util.Env;
import org.zkoss.zk.ui.event.Event;
import org.zkoss.zk.ui.event.Events;
import org.zkoss.zk.ui.util.Clients;

import com.lesco.displaytype.LescoDisplayTypeFactory;

/**
 * UI 34 (31 Dec 2026), UI plan B3 part 2: phone / cell / fax boxes take digits only, as Compiere's NumString box (MDocNumString:
 * every character that is not 0-9 is dropped while typing or pasting; the box stops at the field length).
 * <ul>
 * <li>browser: data-lesco-digits attribute + ONE document-level listener: a paste puts in only its digits ("0300-1234567",
 *     "+92 300 1234567" -> 03001234567 / 923001234567), cut to the field length; any other typed character is dropped at once.</li>
 * <li>server, on change / Enter: the non-digits are removed once more (safety net, e.g. text dropped into the box).</li>
 * </ul>
 * Fields: NumString (AD_Reference 10001972) columns PHONE, CELL, CELL1-CELL4, FAX in form view (Correction of Name/Contacts, Change of
 * Name (Ownership), New Connection Application, New Connection Activation). Other NumString fields (NTN, GST, MDI values, ...) are
 * not changed. All stored values were digits only (local check 31 Dec: 28 of 28).
 * Switch: AD_SysConfig {@value #SYSCONFIG} (no row = Y); N = iDempiere's normal text box.
 */
public class LescoDigitsEditor extends WStringEditor {

	public static final String SYSCONFIG = "LESCO_UI_PHONE_DIGITS";
	private static final Set<String> COLUMNS = Set.of("PHONE", "CELL", "CELL1", "CELL2", "CELL3", "CELL4", "FAX");
	private static final String MARK = "data-lesco-digits";

	private static final String CLIENT_JS = "(function(){if(window.lescoDigitsOn)return;window.lescoDigitsOn=1;"
			+ "function box(e){var n=e.target;return n&&n.getAttribute&&n.getAttribute('" + MARK + "')==='1'&&!n.readOnly&&!n.disabled?n:null;}"
			+ "document.addEventListener('paste',function(e){var n=box(e);if(!n)return;var d=e.clipboardData||window.clipboardData;if(!d)return;"
			+ "var t=d.getData('text');if(t==null)return;e.preventDefault();var c=t.replace(/\\D/g,'');"
			+ "var s=n.selectionStart,f=n.selectionEnd,v=n.value,nv=v.substring(0,s)+c+v.substring(f);"
			+ "if(n.maxLength>0&&nv.length>n.maxLength)nv=nv.substring(0,n.maxLength);n.value=nv;"
			+ "var p=Math.min(s+c.length,nv.length);try{n.setSelectionRange(p,p);}catch(x){}},true);"
			+ "document.addEventListener('input',function(e){var n=box(e);if(!n)return;var v=n.value;if(!/\\D/.test(v))return;"
			+ "var c=n.selectionStart==null?v.length:n.selectionStart,k=v.substring(0,c).replace(/\\D/g,'').length;"
			+ "n.value=v.replace(/\\D/g,'');try{n.setSelectionRange(k,k);}catch(x){}},true);})();";

	/** true for a phone / cell / fax NumString box of a form */
	public static boolean accepts(GridField field, boolean tableEditor) {
		if (field == null || tableEditor || field.getDisplayType() != LescoDisplayTypeFactory.NUM_STRING
				|| field.getColumnName() == null || !COLUMNS.contains(field.getColumnName().toUpperCase()))
			return false;
		return MSysConfig.getBooleanValue(SYSCONFIG, true, Env.getAD_Client_ID(Env.getCtx()));
	}

	public LescoDigitsEditor(GridField gridField, boolean tableEditor, IEditorConfiguration editorConfiguration) {
		super(gridField, tableEditor, editorConfiguration);
		getComponent().setClientAttribute(MARK, "1");
		installClientJs();
		getComponent().addCallback(org.zkoss.zk.ui.sys.ComponentCtrl.AFTER_PAGE_ATTACHED, t -> installClientJs());
	}

	private static void installClientJs() {
		if (org.zkoss.zk.ui.Executions.getCurrent() != null)
			Clients.evalJavaScript(CLIENT_JS);
	}

	@Override
	public void onEvent(Event event) {
		if (Events.ON_CHANGE.equals(event.getName()) || Events.ON_OK.equals(event.getName())) {
			String shown = getComponent().getValue();
			if (shown != null) {
				String digits = shown.replaceAll("\\D", "");
				if (!digits.equals(shown))
					getComponent().setValue(digits);
			}
		}
		super.onEvent(event);
	}
}
