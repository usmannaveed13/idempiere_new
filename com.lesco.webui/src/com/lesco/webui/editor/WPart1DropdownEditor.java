package com.lesco.webui.editor;

import java.util.ArrayList;
import java.util.List;

import org.adempiere.util.GridRowCtx;
import org.adempiere.webui.component.Combobox;
import org.adempiere.webui.editor.IEditorConfiguration;
import org.adempiere.webui.editor.WEditor;
import org.adempiere.webui.event.ValueChangeEvent;
import org.compiere.model.GridField;
import org.zkoss.zk.ui.event.Event;
import org.zkoss.zk.ui.event.Events;
import org.zkoss.zul.Comboitem;

/**
 * Part 1 of the LESCO ReferenceType editor when part 1 is a Table reference:
 * a read-only dropdown (label shown as stored in the display column), value = the KEY as plain text
 * (e.g. label "09" has key "9"). Empty first entry. A stored key that is not in the list is added as an
 * extra entry (shown with the stored key) so existing data is never lost or changed.
 *
 * INIT ORDER: the WEditor constructor calls setReadWrite()/setMandatory() before this class' fields are
 * initialised, so the fields have NO initializer and the methods touched by super() are null-safe.
 */
public final class WPart1DropdownEditor extends WEditor {

	/** One dropdown entry: key = saved text, label = shown text (both exactly as read from the DB) */
	public record Item(String key, String label) {}

	private static final String[] EVENTS = new String[] { Events.ON_SELECT };

	// --- no initializers on purpose (see class comment) ---
	private Combobox combo;
	private List<Item> items;
	private Boolean readWrite;
	private String value;                // last committed key (null = empty)
	private Comboitem extra;             // item for a stored key that is not in the list
	private Boolean integerValue;        // TRUE = getValue() returns the key as Integer

	/**
	 * For a normal Table column whose lookup key is an ID: hand the key to the model as Integer,
	 * as the core table editor does (ReferenceType part 1 keeps the default, plain text).
	 */
	public WPart1DropdownEditor asIntegerValue() {
		integerValue = Boolean.TRUE;
		return this;
	}

	private Object toValue(String key) {
		if (key == null || key.isEmpty())
			return null;
		return Boolean.TRUE.equals(integerValue) ? (Object) Integer.valueOf(key) : key;
	}

	public WPart1DropdownEditor(GridField gridField, List<Item> items, boolean tableEditor,
			IEditorConfiguration editorConfiguration) {
		super(new Combobox(), gridField, tableEditor, editorConfiguration);
		final boolean rw = readWrite == null || readWrite.booleanValue();
		this.items = new ArrayList<>(items);
		this.combo = (Combobox) getComponent();
		// only entries of the list can be chosen: client-side readOnly only (server flag must stay false,
		// otherwise ValidateReadonlyComponent rejects onChange/onSelect)
		combo.setWidgetListener("onBind", "this.getInputNode().readOnly = true;");
		combo.setHflex("1");
		Comboitem empty = new Comboitem("");
		empty.setValue("");
		combo.appendChild(empty);
		for (Item it : this.items) {
			Comboitem ci = new Comboitem(it.label() == null ? "" : it.label());
			ci.setValue(it.key());
			combo.appendChild(ci);
		}
		combo.setSelectedItem(empty);
		setReadWrite(rw);
	}

	@Override
	public void setValue(Object newValue) {
		if (combo == null)
			return;
		String key = newValue == null ? "" : newValue.toString().trim();
		if (extra != null) {                          // drop the extra entry of the previous value
			if (combo.getSelectedItem() == extra)
				combo.setSelectedItem(null);
			combo.removeChild(extra);
			extra = null;
		}
		Comboitem found = null;
		for (Comboitem ci : combo.getItems()) {
			if (key.equals(itemKey(ci))) {
				found = ci;
				break;
			}
		}
		if (found == null && !key.isEmpty()) {         // not in the list: keep and show the stored key
			found = new Comboitem(key);
			found.setValue(key);
			combo.appendChild(found);
			extra = found;
		}
		if (found == null)
			found = combo.getItemAtIndex(0);           // empty entry
		combo.setSelectedItem(found);
		value = key.isEmpty() ? null : key;
	}

	@Override
	public Object getValue() {
		if (combo == null)
			return null;
		return toValue(selectedKey());
	}

	/** @return key of the selected entry, null for no / the empty entry */
	private String selectedKey() {
		Comboitem sel = combo.getSelectedItem();
		if (sel == null)
			return null;
		String key = itemKey(sel);
		return key.isEmpty() ? null : key;
	}

	/** Key of a dropdown entry. Comboitem.getValue() is generic: read it into an Object first, so a
	 *  call like String.valueOf(item.getValue()) can never bind to String.valueOf(char[]). */
	private static String itemKey(Comboitem ci) {
		Object v = ci.getValue();
		return v == null ? "" : v.toString().trim();
	}

	@Override
	public String getDisplay() {
		if (combo == null)
			return "";
		Comboitem sel = combo.getSelectedItem();
		return sel == null || sel.getLabel() == null ? "" : sel.getLabel();
	}

	@Override
	public void onEvent(Event event) throws Exception {
		if (combo == null || !Events.ON_SELECT.equals(event.getName()))
			return;
		String old = value;
		String now = selectedKey();
		if (old == null ? now == null : old.equals(now))
			return;
		value = now;
		fireValueChange(new ValueChangeEvent(this, getColumnName(), toValue(old), toValue(now)));
	}

	@Override
	public String[] getEvents() {
		return EVENTS;
	}

	@Override
	public void setReadWrite(boolean rw) {
		readWrite = Boolean.valueOf(rw);
		if (combo != null)
			combo.setEnabled(rw);
	}

	@Override
	public boolean isReadWrite() {
		return readWrite == null || readWrite.booleanValue();
	}

	@Override
	public boolean isNullOrEmpty() {
		return getValue() == null;
	}

	@Override
	public String getDisplayTextForGridView(GridRowCtx gridRowCtx, Object v) {
		setValue(v);
		return getDisplay();
	}
}
