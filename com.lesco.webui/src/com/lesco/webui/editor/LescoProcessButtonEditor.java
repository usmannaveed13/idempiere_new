package com.lesco.webui.editor;

import org.adempiere.webui.editor.IEditorConfiguration;
import org.adempiere.webui.editor.WButtonEditor;
import org.compiere.model.GridField;
import org.zkoss.zk.ui.event.Event;
import org.zkoss.zk.ui.event.Events;

/**
 * UI 35 (plan B4): iDempiere's normal process button, plus {@link LescoButtonLock}: a click while the same window's process
 * dialog is still open / running is ignored. Everything else is iDempiere's WButtonEditor.
 */
public class LescoProcessButtonEditor extends WButtonEditor {

	public LescoProcessButtonEditor(GridField gridField, boolean tableEditor, IEditorConfiguration editorConfiguration) {
		super(gridField, tableEditor, editorConfiguration);
	}

	@Override
	public void onEvent(Event event) throws Exception {
		if (Events.ON_CLICK.equals(event.getName()) && LescoButtonLock.blocked(this))
			return;
		super.onEvent(event);
	}
}
