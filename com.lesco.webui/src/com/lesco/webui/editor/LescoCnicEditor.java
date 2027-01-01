package com.lesco.webui.editor;

import org.adempiere.webui.editor.IEditorConfiguration;
import org.adempiere.webui.editor.WStringEditor;
import org.adempiere.webui.event.ValueChangeEvent;
import org.compiere.model.GridField;
import org.compiere.model.MSysConfig;
import org.compiere.util.DisplayType;
import org.compiere.util.Env;
import org.zkoss.zk.ui.WrongValueException;
import org.zkoss.zk.ui.event.Event;
import org.zkoss.zk.ui.event.Events;
import org.zkoss.zk.ui.util.Clients;

/**
 * UI 33 (30 Dec 2026), UI plan B3 part 1: CNIC box with dashes while typing, as Compiere does with the AD VFormat "00000-0000000-0".
 * <p>
 * Problem: iDempiere's own mask for VFormat (jQuery masked input, set with the text box's onBind) does not run in the LESCO windows
 * (iDempiere clears that onBind when the box leaves the page), so no dashes appeared and the server check then emptied the box with
 * the message "...does not match the required regular expression: [0-9][0-9]...".
 * <p>
 * Now, for text fields (String) whose AD VFormat is {@value #CNIC_MASK}:
 * <ul>
 * <li>browser: digits only; the dashes are put in while typing / pasting (3520212345671 or 35202-1234567-1 -> 35202-1234567-1);
 *     letters and a 14th digit are dropped. One document-level listener for all marked boxes (data-lesco-mask), as UI 32.</li>
 * <li>server, on change / Enter: 13 digits with or without dashes are stored as 35202-1234567-1 (the AD format, as Compiere);
 *     an empty box is left empty; anything else: the typed text STAYS in the box with the error
 *     "CNIC needs 13 digits: 00000-0000000-0" and the old value is kept (no save of a half CNIC).</li>
 * </ul>
 * Values already stored without dashes are shown as stored until the user changes them.
 * Switch: AD_SysConfig {@value #SYSCONFIG} (no row = Y); N = iDempiere's normal text box with its own VFormat handling.
 */
public class LescoCnicEditor extends WStringEditor {

	public static final String SYSCONFIG = "LESCO_UI_CNIC_MASK";
	public static final String CNIC_MASK = "00000-0000000-0";
	private static final int DIGITS = 13;
	private static final String MARK = "data-lesco-mask";

	/**
	 * Browser, once per page: on every input into a marked box keep the digits (at most as many as the mask has 0s) and put the
	 * mask's other characters (the dashes) between them; the cursor stays after the same digit.
	 */
	private static final String CLIENT_JS = "(function(){if(window.lescoMaskOn)return;window.lescoMaskOn=1;"
			+ "function fmt(m,d){var o='',i=0;for(var k=0;k<m.length&&i<d.length;k++){o+=m.charAt(k)==='0'?d.charAt(i++):m.charAt(k);}return o;}"
			+ "document.addEventListener('input',function(e){var n=e.target,m=n&&n.getAttribute&&n.getAttribute('" + MARK + "');"
			+ "if(!m||n.readOnly||n.disabled)return;var v=n.value,max=m.split('0').length-1;"
			+ "var c=n.selectionStart==null?v.length:n.selectionStart,dc=v.substring(0,c).replace(/\\D/g,'').length;"
			+ "var d=v.replace(/\\D/g,'').substring(0,max),o=fmt(m,d);if(o===v)return;n.value=o;"
			+ "var p=0,s=0;if(dc>0){for(;p<o.length;p++){if(/\\d/.test(o.charAt(p))&&++s===dc){p++;break;}}}"
			+ "try{n.setSelectionRange(p,p);}catch(x){}},true);})();";

	/** true for a form text field with the CNIC VFormat */
	public static boolean accepts(GridField field, boolean tableEditor) {
		if (field == null || tableEditor || field.getDisplayType() != DisplayType.String || !CNIC_MASK.equals(field.getVFormat()))
			return false;
		return MSysConfig.getBooleanValue(SYSCONFIG, true, Env.getAD_Client_ID(Env.getCtx()));
	}

	public LescoCnicEditor(GridField gridField, boolean tableEditor, IEditorConfiguration editorConfiguration) {
		super(gridField, tableEditor, editorConfiguration);
		getComponent().setWidgetListener("onBind", null);        // iDempiere's jQuery mask off: this editor does it
		getComponent().setClientAttribute(MARK, CNIC_MASK);
		getComponent().setPlaceholder(CNIC_MASK);
		installClientJs();
		getComponent().addCallback(org.zkoss.zk.ui.sys.ComponentCtrl.AFTER_PAGE_ATTACHED, t -> installClientJs());
	}

	private static void installClientJs() {
		if (org.zkoss.zk.ui.Executions.getCurrent() != null)
			Clients.evalJavaScript(CLIENT_JS);
	}

	/** 13 digits (dashes / spaces around them allowed) -> 00000-0000000-0; null if the text is not a whole CNIC */
	static String format(String text) {
		if (text == null || !text.trim().matches("[0-9\\-\\s]*"))
			return null;
		String d = text.replaceAll("\\D", "");
		if (d.length() != DIGITS)
			return null;
		return d.substring(0, 5) + "-" + d.substring(5, 12) + "-" + d.substring(12);
	}

	@Override
	public void onEvent(Event event) {
		if (Events.ON_CHANGE.equals(event.getName()) || Events.ON_OK.equals(event.getName())) {
			String shown = getComponent().getValue();
			if (shown != null && !shown.trim().isEmpty()) {
				String cnic = format(shown);
				if (cnic == null) {
					String name = getGridField() == null ? null : getGridField().getHeader();
					throw new WrongValueException(getComponent(), (name == null || name.isBlank() ? "CNIC" : name.trim())
							+ " needs 13 digits: " + CNIC_MASK + " (for example 35202-1234567-1). Old value kept.");
				}
				if (!cnic.equals(shown))
					getComponent().setValue(cnic);
			} else {
				// emptied: iDempiere's own check would refuse "" (it does not match the VFormat) - clear the value here
				Object old = getGridField() == null ? null : getGridField().getValue();
				if (old != null && !old.toString().isEmpty())
					fireValueChange(new ValueChangeEvent(this, getColumnName(), old, null));
				setValue(null);                                      // box empty, iDempiere's "old value" = empty
				return;
			}
		}
		super.onEvent(event);
	}
}
