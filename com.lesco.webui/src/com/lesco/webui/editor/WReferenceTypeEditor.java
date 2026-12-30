package com.lesco.webui.editor;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.logging.Level;

import org.adempiere.util.GridRowCtx;
import org.adempiere.webui.component.ComboEditorBox;
import org.adempiere.webui.component.Combobox;
import org.adempiere.webui.component.NumberBox;
import org.adempiere.webui.editor.IEditorConfiguration;
import org.adempiere.webui.editor.WEditor;
import org.adempiere.webui.editor.WebEditorFactory;
import org.adempiere.webui.event.ValueChangeEvent;
import org.compiere.model.GridField;
import org.compiere.model.Lookup;
import org.compiere.model.MLookup;
import org.compiere.util.CLogger;
import org.compiere.util.DisplayType;
import org.adempiere.webui.util.ZKUpdateUtil;
import org.zkoss.zk.ui.Component;
import org.zkoss.zk.ui.WrongValueException;
import org.zkoss.zk.ui.HtmlBasedComponent;
import org.zkoss.zul.Div;
import org.zkoss.zul.Hlayout;
import org.zkoss.zul.Style;
import org.zkoss.zul.Textbox;
import org.zkoss.zul.impl.InputElement;

/**
 * LESCO ReferenceType editor: 3 child editors in one row; value = "Batch-OU-Consumer" (String),
 * e.g. "41-140-9001800" (no padding, exactly 2 dashes). All parts empty -> null.
 * <ul>
 * <li>Part 1: always a plain text box, value kept exactly as typed (trimmed only); "-" is not allowed.</li>
 * <li>Part 2: editor of the part column's own display type (lookup), unchanged.</li>
 * <li>Part 3: editor of the part column's own display type, new user input limited to
 *     {@link #PART3_MAX_LENGTH} characters (fixed team-lead decision, not the column length).
 *     Existing longer values still load and display and are never truncated.</li>
 * </ul>
 *
 * INIT ORDER: WEditor's constructor calls setReadWrite()/setMandatory() BEFORE the fields of this
 * class are initialised. Therefore the fields below deliberately have NO initializer
 * (a "= ..." initializer would run after super() and overwrite what super stored), and every
 * method touched by super() is null-safe.
 */
public class WReferenceTypeEditor extends WEditor {

	private static final CLogger log = CLogger.getCLogger(WReferenceTypeEditor.class);
	private static final String SEP = "-";
	/** Fixed maximum length of NEW user input in part 3 (team-lead decision; ignores AD_Column.FieldLength) */
	public static final int PART3_MAX_LENGTH = 7;
	private static final String MSG_PART1_SEP = "Part 1 cannot contain the character '-'";
	private static final String MSG_PART3_LEN = "Part 3 can have at most " + PART3_MAX_LENGTH + " characters";
	private static final String[] NO_EVENTS = new String[0];
	/** Fixed part widths (Swing-like layout); parts never shrink (Consolidated View) */
	private static final String[] PART_WIDTH = { "58px", "75px", "120px" };

	// --- no initializers on purpose (see class comment) ---
	private List<GridField> partFields;
	private List<WEditor> parts;          // created after super()
	private Boolean readWrite;            // may already be set by super()
	private Boolean mandatoryState;       // may already be set by super()
	private String value;                 // last committed value
	private boolean updating;             // true while populating children (default false)

	public WReferenceTypeEditor(GridField gridField, List<GridField> partFields,
			boolean tableEditor, IEditorConfiguration editorConfiguration) {
		super(new Div(), gridField, tableEditor, editorConfiguration);

		// state stored by super() (null if super did not call us)
		final boolean rw = readWrite == null || readWrite.booleanValue();
		final boolean mand = mandatoryState != null && mandatoryState.booleanValue();

		this.partFields = new ArrayList<>(partFields);
		Div div = (Div) getComponent();
		div.setSclass("lesco-reftype");
		div.setStyle("min-width:max-content;");
		// part 1 is select-only (readonly input) but must look like part 2: white, normal text.
		// Scoped to this editor; an enabled readonly input only, so a truly read-only (disabled)
		// field keeps the normal iDempiere read-only look.
		Style look = new Style();
		look.setContent(".lesco-reftype .z-combobox-input[readonly]:not([disabled]):not(:focus) { "
				+ "background-color: #fff !important; color: inherit !important; }");
		div.appendChild(look);
		Hlayout row = new Hlayout();
		row.setSpacing("2px");
		row.setValign("middle");
		row.setStyle("display:flex;flex-wrap:nowrap;align-items:center;gap:2px;"
				+ "width:max-content;white-space:nowrap;");
		div.appendChild(row);

		IEditorConfiguration cfg = new IEditorConfiguration() {
			@Override public Boolean getReadonly()  { return Boolean.valueOf(!rw); }
			@Override public Boolean getMandatory() { return Boolean.valueOf(mand); }
		};

		List<WEditor> list = new ArrayList<>(ReferenceTypeParts.PARTS);
		for (int i = 0; i < this.partFields.size(); i++) {
			final int idx = i;
			GridField pf = this.partFields.get(i);
			// FIX 2: part 1 = dropdown when it is a Table reference (items loaded in ReferenceTypeParts)
			List<WPart1DropdownEditor.Item> items = idx == 0 ? ReferenceTypeParts.part1Items(pf) : null;
			WEditor child = items != null
					? new WPart1DropdownEditor(pf, items, tableEditor, cfg)
					: WebEditorFactory.getEditor(null, pf, tableEditor, cfg);
			if (child instanceof WPart1DropdownEditor d && typing())
				d.typeable(() -> focusPart(1));
			if (child == null)
				throw new IllegalStateException("No editor for ReferenceType part " + pf.getColumnName());
			if (idx == 0 && items == null)
				restrictPart1(child);
			else if (idx == ReferenceTypeParts.PARTS - 1)
				limitPart3(child);
			if (!tableEditor && idx < PART_WIDTH.length)
				fixPartSize(child, PART_WIDTH[idx]);
			if (idx == 1) {
				if (typing())
					makeTypeable(child);
				else
					makeSelectOnly(child);
			}
			child.addValueChangeListener(e -> onPartChanged(idx));
			row.appendChild(child.getComponent());
			list.add(child);
			if (log.isLoggable(Level.CONFIG))
				log.config(gridField.getColumnName() + " part " + (idx + 1) + "=" + pf.getColumnName()
						+ " displayType=" + pf.getDisplayType() + " numericKey=" + isNumericKey(pf));
		}
		this.parts = list;               // published last
		setReadWrite(rw);
		setMandatory(mand);
		if (typing()) {
			// paste of a whole Reference No into any part: the browser sends it here instead of into one box
			div.setWidgetListener("onBind", PASTE_JS);
			div.addEventListener(ON_REF_PASTE, e -> {
				if (e.getData() instanceof java.util.Map<?, ?> m && m.get("t") != null)
					onPaste(String.valueOf(m.get("t")));
			});
		}
	}

	// ---------------- UI plan A1 (29 Dec 2026): type / paste in the Reference No ----------------

	/** AD_SysConfig switch, default Y; N = the old select-only Batch and OU dropdowns, no paste handling */
	public static final String SYSCONFIG_TYPING = "LESCO_UI_REFNO_TYPING";
	private static final String ON_REF_PASTE = "onLescoRefPaste";
	/** a whole Reference No: 3 pieces separated by "-", "/" or spaces, e.g. 11-11721-7699001 or 11 / 11721 / 7699001 */
	private static final java.util.regex.Pattern WHOLE_REF =
			java.util.regex.Pattern.compile("^\\s*([^-/\\s]+)\\s*[-/\\s]\\s*([^-/\\s]+)\\s*[-/\\s]\\s*(\\d+)\\s*$");
	/** browser: a paste into any part that looks like a whole Reference No goes to the server, not into the box */
	private static final String PASTE_JS = "var n=this.$n(),w=this;if(!n||n._lescoPaste)return;n._lescoPaste=1;"
			+ "n.addEventListener('paste',function(e){var d=e.clipboardData||window.clipboardData;if(!d)return;var t=d.getData('text');"
			+ "if(!t||!/^\\s*[^-\\/\\s]+\\s*[-\\/\\s]\\s*[^-\\/\\s]+\\s*[-\\/\\s]\\s*\\d+\\s*$/.test(t))return;"
			+ "var i=e.target;if(i&&(i.readOnly||i.disabled))return;e.preventDefault();e.stopPropagation();"
			+ "zAu.send(new zk.Event(w,'" + ON_REF_PASTE + "',{t:t},{toServer:true}));},true);";

	private static boolean typing() {
		return org.compiere.model.MSysConfig.getBooleanValue(SYSCONFIG_TYPING, true,
				org.compiere.util.Env.getAD_Client_ID(org.compiere.util.Env.getCtx()));
	}

	/** The input of a part's component (dropdown, number box or text box) */
	private static Component inputOf(Component c) {
		if (c instanceof ComboEditorBox box)
			return box.getCombobox();
		if (c instanceof NumberBox nb)
			return nb.getDecimalbox();
		return c;
	}

	/** The inputs of the 3 parts (UI plan B1: Enter in any part runs Details) */
	public List<Component> partInputs() {
		List<Component> list = new ArrayList<>();
		if (parts != null)
			for (WEditor p : parts)
				list.add(inputOf(p.getComponent()));
		return list;
	}

	/** Puts the cursor into part idx (after a typed part was taken) */
	private void focusPart(int idx) {
		if (parts != null && idx < parts.size() && inputOf(parts.get(idx).getComponent()) instanceof HtmlBasedComponent h)
			h.focus();
	}

	/** Part 2 (core lookup dropdown): typing allowed, checked against its list (see onPart2Typed) */
	private void makeTypeable(WEditor child) {
		if (!(inputOf(child.getComponent()) instanceof Combobox cb)) {
			makeSelectOnly(child);
			return;
		}
		cb.setAutocomplete(false);      // "1" must not become the first OU starting with 1
		cb.setAutodrop(false);
		cb.addEventListener(org.zkoss.zk.ui.event.Events.ON_CHANGING, e -> onPart2Typed(cb, e, false));
		cb.addEventListener(org.zkoss.zk.ui.event.Events.ON_CHANGE, e -> onPart2Typed(cb, e, true));
	}

	/** Normalised number text ("011721" -> "11721"), or null if not a whole number */
	private static String number(String s) {
		if (s == null || !s.trim().matches("\\d{1,18}"))
			return null;
		return new java.math.BigInteger(s.trim()).toString();
	}

	/** Entry of a dropdown whose label (or, with byKey, key) is the text, case-insensitive or the same number */
	private static org.zkoss.zul.Comboitem findItem(Combobox cb, String text, boolean byKey) {
		String t = text.trim();
		String n = number(t);
		for (org.zkoss.zul.Comboitem ci : cb.getItems()) {
			String label = ci.getLabel() == null ? "" : ci.getLabel().trim();
			if (!label.isEmpty() && (t.equalsIgnoreCase(label) || (n != null && n.equals(number(label)))))
				return ci;
		}
		if (byKey)
			for (org.zkoss.zul.Comboitem ci : cb.getItems())
				if (ci.getValue() != null && t.equals(String.valueOf((Object) ci.getValue()).trim()))
					return ci;
		return null;
	}

	/** true if no other entry's label starts with the text (so the user cannot mean a longer one) */
	private static boolean onlyOne(Combobox cb, String text, org.zkoss.zul.Comboitem hit) {
		String t = text.trim().toLowerCase();
		for (org.zkoss.zul.Comboitem ci : cb.getItems())
			if (ci != hit && ci.getLabel() != null && ci.getLabel().trim().toLowerCase().startsWith(t))
				return false;
		return true;
	}

	/** Committed value of part 2 as its editor expects it (Integer key for an *_ID lookup) */
	private Object committedPart(int idx) {
		return toPartValue(idx, partFields.get(idx), committedPiece(idx));
	}

	/** Takes entry hit of part 2 through the core editor's own select handling (fires its value change) */
	private boolean takePart2(Combobox cb, org.zkoss.zul.Comboitem hit) {
		Object committed = committedPart(1);
		if (committed != null && committed.toString().equals(String.valueOf((Object) hit.getValue())))
			return false;               // already the value
		cb.setSelectedItem(hit);
		org.zkoss.zk.ui.event.Events.sendEvent(new org.zkoss.zk.ui.event.Event(org.zkoss.zk.ui.event.Events.ON_SELECT, cb));
		return true;
	}

	/**
	 * Part 2 typed text. While typing: an entry that no other entry can still be meant (all OU codes have 5 digits) is
	 * taken at once and the cursor goes to part 3. On leaving the box / Enter: the entry is taken, or, if the text is
	 * not in the list, the last value is put back and an error is shown. An empty box is left to the core editor.
	 */
	private void onPart2Typed(Combobox cb, org.zkoss.zk.ui.event.Event e, boolean finished) {
		if (updating || parts == null || !isReadWrite())
			return;
		String text = e instanceof org.zkoss.zk.ui.event.InputEvent ie ? ie.getValue() : cb.getValue();
		text = text == null ? "" : text.trim();
		if (text.isEmpty())
			return;
		org.zkoss.zul.Comboitem hit = findItem(cb, text, false);
		if (hit != null) {
			if (finished) {
				takePart2(cb, hit);
			} else if (onlyOne(cb, text, hit) && takePart2(cb, hit)) {
				focusPart(2);
			}
			return;
		}
		if (finished) {
			updating = true;
			try {
				parts.get(1).setValue(committedPart(1));
			} finally {
				updating = false;
			}
			LescoEnterKey.markRejected();    // B1: this Enter must not run Details
			String name = partFields.get(1).getHeader();
			throw new WrongValueException(cb, "\"" + text + "\" is not in the " + (name == null ? "" : name) + " list. Old value kept.");
		}
	}

	/**
	 * A whole Reference No pasted into any part (11-11721-7699001, 11/11721/7699001, 11 11721 7699001):
	 * part 1 = batch (entry of its list), part 2 = the code shown in the OU list (the stored key, e.g. 184, also works),
	 * part 3 = consumer number (at most PART3_MAX_LENGTH digits). All three are checked first; nothing changes on an error.
	 */
	private void onPaste(String text) {
		if (parts == null || !isReadWrite())
			return;
		java.util.regex.Matcher m = WHOLE_REF.matcher(text == null ? "" : text);
		if (!m.matches())
			return;
		String p1 = m.group(1), p2 = m.group(2), p3 = m.group(3);
		WEditor e1 = parts.get(0), e2 = parts.get(1), e3 = parts.get(2);
		if (p1.contains(SEP))
			throw new WrongValueException(errorTarget(e1), MSG_PART1_SEP);
		if (p3.length() > PART3_MAX_LENGTH)
			throw new WrongValueException(errorTarget(e3), MSG_PART3_LEN);
		// part 2 first (no change yet): find the OU entry
		Object v2 = p2;
		org.zkoss.zul.Comboitem hit2 = null;
		if (inputOf(e2.getComponent()) instanceof Combobox cb2) {
			hit2 = findItem(cb2, p2, true);
			if (hit2 == null) {
				String name = partFields.get(1).getHeader();
				throw new WrongValueException(cb2, "\"" + p2 + "\" is not in the " + (name == null ? "" : name) + " list. Nothing pasted.");
			}
		} else {
			v2 = toPartValue(1, partFields.get(1), p2);
		}
		updating = true;
		try {
			if (e1 instanceof WPart1DropdownEditor d) {
				if (!d.selectTyped(p1)) {
					String name = partFields.get(0).getHeader();
					throw new WrongValueException(errorTarget(e1), "\"" + p1 + "\" is not in the " + (name == null ? "" : name)
							+ " list. Nothing pasted.");
				}
			} else {
				e1.setValue(p1);
			}
			if (hit2 != null)
				e2.setValue(hit2.getValue());
			else
				e2.setValue(v2);
			e3.setValue(toPartValue(2, partFields.get(2), p3));
		} finally {
			updating = false;
		}
		// one value change for the whole Reference No (callouts see the final value)
		String old = value;
		String now = (String) getValue();
		if (!(old == null ? now == null : old.equals(now))) {
			value = now;
			fireValueChange(new ValueChangeEvent(this, getColumnName(), old, now));
		}
		focusPart(2);
	}

	// ---------------- part rules ----------------

	/**
	 * Part 2 dropdown: select-only (no typing) on the CLIENT side only. The server-side readonly flag
	 * must stay false, otherwise ValidateReadonlyComponent rejects onChange/onSelect.
	 */
	private static void makeSelectOnly(WEditor child) {
		Component c = child.getComponent();
		if (c instanceof ComboEditorBox box)
			clientReadOnly(box.getCombobox());
		else if (c instanceof Combobox cb)
			clientReadOnly(cb);
	}

	/** Sets the DOM input readOnly when the widget is bound; no server-side setReadonly */
	static void clientReadOnly(Combobox cb) {
		cb.setWidgetListener("onBind", "this.getInputNode().readOnly = true;");
	}

	/** Part 1 text box: client-side regex constraint blocks "-" (server-side guard in onPartChanged) */
	private static void restrictPart1(WEditor child) {
		if (child.getComponent() instanceof Textbox tb)
			tb.setConstraint("/^[^" + SEP + "]*$/: " + MSG_PART1_SEP);
	}

	/** All three parts (dropdowns and text-box fallback): fixed width, no hflex, cannot shrink */
	private static void fixPartSize(WEditor child, String w) {
		Component c = child.getComponent();
		if (c instanceof ComboEditorBox box) {
			// the width must go on the real input (inner Combobox), not on the wrapper Div
			applyFixedWidth(box.getCombobox(), w);
			ZKUpdateUtil.setHflex(box, null);
			ZKUpdateUtil.setWidth(box, null);
			appendStyle(box, "flex-shrink:0; white-space:nowrap");
		} else if (c instanceof HtmlBasedComponent hc) {
			applyFixedWidth(hc, w);
		}
	}

	private static void applyFixedWidth(HtmlBasedComponent hc, String w) {
		ZKUpdateUtil.setHflex(hc, null);
		ZKUpdateUtil.setWidth(hc, w);
		appendStyle(hc, "min-width:" + w + "; flex-shrink:0");
	}

	private static void appendStyle(HtmlBasedComponent hc, String css) {
		String old = hc.getStyle();
		hc.setStyle((old == null || old.isBlank() ? "" : old.replaceAll(";?\\s*$", ";")) + css);
	}

	/** Part 3: maxlength on the input (typing / paste); calculator results etc. are caught in onPartChanged */
	private static void limitPart3(WEditor child) {
		Component c = child.getComponent();
		if (c instanceof NumberBox nb)
			nb.getDecimalbox().setMaxlength(PART3_MAX_LENGTH);
		else if (c instanceof InputElement ie)
			ie.setMaxlength(PART3_MAX_LENGTH);
	}

	/** Component that shows the error balloon for a child editor */
	private static Component errorTarget(WEditor child) {
		return child.getComponent() instanceof NumberBox nb ? nb.getDecimalbox() : child.getComponent();
	}

	/** Text of piece idx in the last committed value ("" if none) */
	private String committedPiece(int idx) {
		if (value == null || isEmptyReference(value))
			return "";
		String[] pieces = value.split(SEP, ReferenceTypeParts.PARTS);
		return idx < pieces.length ? pieces[idx].trim() : "";
	}

	// ---------------- value ----------------

	@Override
	public void setValue(Object newValue) {
		if (parts == null)
			return;
		updating = true;
		try {
			String s = newValue == null ? "" : newValue.toString().trim();
			boolean empty = isEmptyReference(s);       // null, "", "--" ...
			String[] pieces = empty ? new String[0] : s.split(SEP, ReferenceTypeParts.PARTS);
			for (int i = 0; i < parts.size(); i++) {
				String piece = i < pieces.length ? pieces[i].trim() : "";
				parts.get(i).setValue(toPartValue(i, partFields.get(i), piece));
			}
			value = empty ? null : s;
		} finally {
			updating = false;
		}
	}

	@Override
	public Object getValue() {
		if (parts == null)
			return null;
		StringBuilder sb = new StringBuilder();
		boolean any = false;
		for (int i = 0; i < parts.size(); i++) {
			if (i > 0)
				sb.append(SEP);
			String p = partToString(parts.get(i).getValue());
			if (!p.isEmpty())
				any = true;
			sb.append(p);
		}
		return any ? sb.toString() : null;           // never "--"
	}

	@Override
	public String getDisplay() {
		if (parts == null)
			return "";
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < parts.size(); i++) {
			if (i > 0)
				sb.append(SEP);
			String d = parts.get(i).getDisplay();
			sb.append(d == null ? "" : d);
		}
		return isEmptyReference(sb.toString()) ? "" : sb.toString();
	}

	/**
	 * A child changed. Part 1 must not contain "-" and NEW input of part 3 must not exceed
	 * PART3_MAX_LENGTH: such input is reverted to the last committed piece, an error is shown and
	 * NO value change is fired. A part whose text did not change (e.g. a stored 8-digit part 3 while
	 * the user edits part 2) is never rejected or truncated.
	 */
	private void onPartChanged(int idx) {
		if (updating)
			return;
		if (idx == 0 || idx == ReferenceTypeParts.PARTS - 1) {
			WEditor child = parts.get(idx);
			String text = partToString(child.getValue());
			if (!text.equals(committedPiece(idx))) {
				String error = null;
				if (idx == 0 && text.contains(SEP))
					error = MSG_PART1_SEP;
				else if (idx != 0 && text.length() > PART3_MAX_LENGTH)
					error = MSG_PART3_LEN;
				if (error != null) {
					updating = true;
					try {
						child.setValue(toPartValue(idx, partFields.get(idx), committedPiece(idx)));
					} finally {
						updating = false;
					}
					LescoEnterKey.markRejected();    // B1: this Enter must not run Details
					throw new WrongValueException(errorTarget(child), error);
				}
			}
		}
		String old = value;
		String now = (String) getValue();
		if (old == null ? now == null : old.equals(now))
			return;
		value = now;
		fireValueChange(new ValueChangeEvent(this, getColumnName(), old, now));
	}

	/** null, "", "--", "- -" ... = all parts empty */
	private static boolean isEmptyReference(String s) {
		return s == null || s.replace(SEP, "").isBlank();
	}

	/** Exact stored text of one part: BigDecimal -> plain (no 1E+3, no .0), others as is (trimmed) */
	private static String partToString(Object v) {
		if (v == null)
			return "";
		if (v instanceof BigDecimal bd)
			return bd.stripTrailingZeros().toPlainString();
		return v.toString().trim();
	}

	/**
	 * Convert one text piece to what the part's editor expects. Never throws.
	 * Part 1 (idx 0): NO conversion - the text as is (leading zeros kept).
	 * Lookup: key type decided from the lookup's key column (same rule as MLookup:
	 * KeyColumn ends with "_ID" -> Integer, otherwise String).
	 */
	private static Object toPartValue(int idx, GridField pf, String piece) {
		if (piece.isEmpty())
			return null;
		if (idx == 0)
			return piece;
		int dt = pf.getDisplayType();
		try {
			if (DisplayType.isLookup(dt))
				return isNumericKey(pf) ? (Object) Integer.valueOf(piece) : piece;
			if (DisplayType.isNumeric(dt))
				return new BigDecimal(piece);
		} catch (NumberFormatException e) {
			log.log(Level.FINE, "Not a number for part " + pf.getColumnName() + ": '" + piece + "'");
			return null;
		}
		return piece;
	}

	private static boolean isNumericKey(GridField pf) {
		Lookup l = pf.getLookup();
		return l instanceof MLookup ml && ml.getLookupInfo() != null
				&& ml.getLookupInfo().KeyColumn != null
				&& ml.getLookupInfo().KeyColumn.endsWith("_ID");
	}

	@Override
	public void onEvent(org.zkoss.zk.ui.event.Event event) throws Exception {
		// Child editors handle their own events (getEvents() returns none); nothing to do here.
	}

	// ---------------- state (all null-safe: called from WEditor's constructor) ----------------

	@Override
	public void setReadWrite(boolean rw) {
		readWrite = Boolean.valueOf(rw);
		if (parts != null)
			for (WEditor p : parts)
				p.setReadWrite(rw);
	}

	@Override
	public boolean isReadWrite() {
		return readWrite == null || readWrite.booleanValue();
	}

	@Override
	public void setMandatory(boolean mandatory) {
		super.setMandatory(mandatory);
		mandatoryState = Boolean.valueOf(mandatory);
		if (parts != null)
			for (WEditor p : parts)
				p.setMandatory(mandatory);
	}

	@Override
	public void dynamicDisplay(Properties ctx) {
		super.dynamicDisplay(ctx);
		if (parts != null)
			for (WEditor p : parts)
				p.dynamicDisplay(ctx);
	}

	@Override
	public boolean isNullOrEmpty() {
		return getValue() == null;
	}

	@Override
	public boolean isComponentOfEditor(Component comp) {
		if (super.isComponentOfEditor(comp))
			return true;
		if (parts != null)
			for (WEditor p : parts)
				if (p.isComponentOfEditor(comp))
					return true;
		return false;
	}

	@Override
	public String[] getEvents() {
		return NO_EVENTS;     // children own their events
	}

	@Override
	public String getDisplayTextForGridView(GridRowCtx gridRowCtx, Object v) {
		setValue(v);
		return getDisplay();
	}
}
