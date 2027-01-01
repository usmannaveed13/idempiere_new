package com.lesco.webui;

import java.util.List;
import java.util.logging.Level;

import org.adempiere.webui.editor.IEditorConfiguration;
import org.adempiere.webui.editor.WEditor;
import org.adempiere.webui.editor.WStringEditor;
import org.adempiere.webui.editor.WTableDirEditor;
import org.adempiere.webui.factory.IEditorFactory;
import org.compiere.model.GridField;
import org.compiere.model.GridTab;
import org.compiere.util.CLogger;
import org.compiere.util.DisplayType;

import com.lesco.displaytype.LescoDisplayTypeFactory;
import com.lesco.webui.editor.LescoButtonLock;
import com.lesco.webui.editor.LescoCnicEditor;
import com.lesco.webui.editor.LescoProcessButtonEditor;
import com.lesco.webui.editor.LescoDigitsEditor;
import com.lesco.webui.editor.LescoEnterKey;
import com.lesco.webui.editor.LescoSearchDropdown;
import com.lesco.webui.editor.LescoTrimStringEditor;
import com.lesco.webui.editor.ReferenceTypeParts;
import com.lesco.webui.editor.WBillInstalmentSubmitEditor;
import com.lesco.webui.editor.WPart1DropdownEditor;
import com.lesco.webui.editor.WReferenceTypeEditor;

/**
 * Editor factory for LESCO editors. Answers ONLY for ReferenceType (10001664), the text types NumString (10001972)
 * and UnsignedNumNew (10001689), the whitelisted buttons and the Batch field of the Customer Services Queue;
 * returns null otherwise so the normal factory chain continues.
 * Registered with service.ranking=100 (DefaultEditorFactory = 0 and never returns null).
 */
public class LescoEditorFactory implements IEditorFactory {

	private static final CLogger log = CLogger.getCLogger(LescoEditorFactory.class);
	private static final int WINDOW_CS_QUEUE = 1000393;
	private static final String COLUMN_QUEUE_BATCH = "BATCH_NO";
	/** Finalized Customer Service Transactions: filter column BATCH, same reference table (BATCHES_LISTVIEW) */
	private static final int WINDOW_CS_FQUEUE = 1000420;
	private static final String COLUMN_FQUEUE_BATCH = "BATCH";

	/** the batch filter fields that show the batch number as stored ("01", "02", ...) */
	private static boolean isBatchFilter(GridField f) {
		return (f.getAD_Window_ID() == WINDOW_CS_QUEUE && COLUMN_QUEUE_BATCH.equalsIgnoreCase(f.getColumnName()))
				|| (f.getAD_Window_ID() == WINDOW_CS_FQUEUE && COLUMN_FQUEUE_BATCH.equalsIgnoreCase(f.getColumnName()));
	}

	/** UI plan B1: Enter in Customer ID / Reference No / queue Batch runs Details / Filter (only those fields, see LescoEnterKey) */
	private static <T extends WEditor> T withEnter(T editor, boolean tableEditor) {
		try {
			LescoEnterKey.install(editor, tableEditor);
		} catch (Exception e) {
			log.log(Level.WARNING, "Enter key not added for " + editor.getColumnName(), e);
		}
		return editor;
	}

	@Override
	public WEditor getEditor(GridTab gridTab, GridField gridField, boolean tableEditor) {
		return getEditor(gridTab, gridField, tableEditor, null);
	}

	@Override
	public WEditor getEditor(GridTab gridTab, GridField gridField, boolean tableEditor,
			IEditorConfiguration editorConfiguration) {
		// whitelisted buttons only (Bill Installment Submit, CP-52 Submit / Calculate Adjustment); every other button -> null (standard editor)
		if (gridField != null && !tableEditor && gridField.getDisplayType() == DisplayType.Button
				&& WBillInstalmentSubmitEditor.accepts(gridField))
			return new WBillInstalmentSubmitEditor(gridField, tableEditor, editorConfiguration);
		// UI 35 (plan B4): every other form process button of a LESCO window: no second run while the first is not finished
		if (gridField != null && gridField.getDisplayType() == DisplayType.Button && LescoButtonLock.accepts(gridField, tableEditor))
			return new LescoProcessButtonEditor(gridField, tableEditor, editorConfiguration);
		// Customer Services Queue / Finalized filter, Batch: show the batch number as stored ("01"), in order; value = key
		if (gridField != null && isBatchFilter(gridField)) {
			List<WPart1DropdownEditor.Item> items = ReferenceTypeParts.rawTableItems(gridField);
			return items == null ? null
					: withEnter(new WPart1DropdownEditor(gridField, items, tableEditor, editorConfiguration).asIntegerValue(), tableEditor);
		}
		// LESCO text display types NumString (Cell, Phone, Fax, NTN, GST No.) and UnsignedNumNew (Load, readings): iDempiere's default
		// factory does not know them and gives the read-only WUnknownEditor, so such fields could not be typed into in child tabs
		if (gridField != null && (gridField.getDisplayType() == LescoDisplayTypeFactory.NUM_STRING
				|| gridField.getDisplayType() == LescoDisplayTypeFactory.UNSIGNED_NUM_NEW))
			return withEnter(LescoTrimStringEditor.accepts(gridField, tableEditor)   // UI 32: Customer ID without edge spaces
					? new LescoTrimStringEditor(gridField, tableEditor, editorConfiguration)
					: LescoDigitsEditor.accepts(gridField, tableEditor)                 // UI 34: phone / cell / fax digits only
					? new LescoDigitsEditor(gridField, tableEditor, editorConfiguration)
					: new WStringEditor(gridField, tableEditor, editorConfiguration), tableEditor);
		// UI 33 (plan B3): CNIC text fields (AD VFormat 00000-0000000-0): dashes while typing / pasting, as in Compiere
		if (LescoCnicEditor.accepts(gridField, tableEditor))
			return new LescoCnicEditor(gridField, tableEditor, editorConfiguration);
		// UI plan A2 (UI 29): Table / Table Direct / List fields of a form: iDempiere's own dropdown + search while typing
		if (LescoSearchDropdown.accepts(gridField, tableEditor)) {
			try {
				WTableDirEditor editor = new WTableDirEditor(gridField, tableEditor, editorConfiguration);
				LescoSearchDropdown.install(editor);
				return withEnter(editor, tableEditor);
			} catch (Exception e) {
				log.log(Level.WARNING, "Search dropdown failed for " + gridField.getColumnName() + " - standard editor", e);
				return null;
			}
		}
		if (gridField == null || gridField.getDisplayType() != LescoDisplayTypeFactory.REFERENCE_TYPE)
			return null;
		try {
			List<GridField> parts = ReferenceTypeParts.resolve(gridField);
			if (parts != null)
				return withEnter(new WReferenceTypeEditor(gridField, parts, tableEditor, editorConfiguration), tableEditor);
		} catch (Exception e) {
			log.log(Level.WARNING, "ReferenceType editor failed for " + gridField.getColumnName()
					+ " - falling back to text editor", e);
		}
		// fallback: plain editable text editor (NOT the read-only WUnknownEditor)
		return new WStringEditor(gridField, tableEditor, editorConfiguration);
	}
}
