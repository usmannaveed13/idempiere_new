package com.lesco.webui.editor;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.WeakHashMap;
import java.util.logging.Level;

import org.compiere.model.GridField;
import org.compiere.model.GridFieldVO;
import org.compiere.model.MRole;
import org.compiere.model.MSysConfig;
import org.compiere.util.CLogger;
import org.compiere.util.DB;
import org.compiere.util.DisplayType;
import org.compiere.util.Env;
import org.compiere.util.Util;

import com.lesco.displaytype.LescoDisplayTypeFactory;

/** Resolves the 3 part columns named in VFormat ("COL1 COL2 COL3") into stand-alone GridFields. */
public final class ReferenceTypeParts {

	private static final CLogger log = CLogger.getCLogger(ReferenceTypeParts.class);
	public static final int PARTS = 3;

	private ReferenceTypeParts() {}

	/** @return exactly 3 GridFields, or null if VFormat is unusable / a part is missing (WARNING logged) */
	public static List<GridField> resolve(GridField parent) {
		String col = parent.getColumnName();
		String vFormat = readVFormat(parent);
		if (Util.isEmpty(vFormat, true)) {
			log.warning(col + ": VFormat is empty (field and AD_Column) - using plain text editor");
			return null;
		}
		String[] names = vFormat.trim().split("\\s+");
		if (names.length < PARTS) {
			log.warning(col + ": VFormat '" + vFormat + "' has fewer than 3 columns - using plain text editor");
			return null;
		}
		List<GridField> result = new ArrayList<>(PARTS);
		for (int i = 0; i < PARTS; i++) {
			GridField f = createPart(parent, names[i], i);
			if (f == null) {
				log.warning(col + ": part column '" + names[i] + "' not found - using plain text editor");
				return null;
			}
			if (f.getDisplayType() == LescoDisplayTypeFactory.REFERENCE_TYPE) {
				log.warning(col + ": part '" + names[i] + "' is itself ReferenceType - using plain text editor");
				return null;
			}
			result.add(f);
		}
		return result;
	}

	/** VFormat of the field; AD_Column.VFormat as fallback (LESCO keeps it on AD_Column, AD_Field.VFormat is empty) */
	private static String readVFormat(GridField parent) {
		String vf = parent.getVFormat();
		if (!Util.isEmpty(vf, true))
			return vf;
		int columnId = parent.getAD_Column_ID();
		if (columnId > 0)
			return DB.getSQLValueString(null, "SELECT VFormat FROM AD_Column WHERE AD_Column_ID=?", columnId);
		return null;
	}

	private static GridField createPart(GridField parent, String columnName, int index) {
		GridFieldVO pvo = parent.getVO();
		Properties ctx = pvo.ctx;
		GridFieldVO vo = fromField(pvo, ctx, columnName);
		if (vo == null)
			vo = fromColumn(pvo, ctx, columnName);
		if (vo == null)
			return null;
		if (vo.displayType == LescoDisplayTypeFactory.REFERENCE_TYPE) {
			log.warning(parent.getColumnName() + ": part '" + columnName + "' is itself ReferenceType");
			return null;
		}
		vo.IsDisplayed = true;          // part fields are hidden in the tab
		vo.IsReadOnly = false;
		vo.IsUpdateable = true;
		vo.IsMandatory = false;
		List<WPart1DropdownEditor.Item> part1Items = null;
		if (index == 0) {
			// FIX 2: Table reference -> items for a dropdown (null = fall back to the text box)
			part1Items = loadTableItems(parent.getColumnName(), vo);
			// PART 1 is otherwise a plain text box, whatever the part column's display type is:
			// no lookup, no number editor, no conversion (value kept exactly as typed).
			vo.displayType = DisplayType.String;
			vo.lookupInfo = null;
			vo.VFormat = "";             // no input mask / regex on a part
			vo.IsAutocomplete = false;
			vo.IsEncryptedField = false;
		} else if (DisplayType.isLookup(vo.displayType))
			vo.loadLookupInfo();         // lookupInfo is only built for displayed fields
		GridField gf = new GridField(vo);
		if (part1Items != null)
			PART1_ITEMS.put(gf, part1Items);
		PART_FIELDS.put(gf, Boolean.TRUE);
		return gf;
	}

	/** all part fields made here (weakly held): they keep the Reference No rules, not the search dropdown (UI 29) */
	private static final Map<GridField, Boolean> PART_FIELDS = Collections.synchronizedMap(new WeakHashMap<>());

	/** @return true if the field is one of the 3 parts of a Reference No editor */
	public static boolean isPart(GridField field) {
		return field != null && PART_FIELDS.containsKey(field);
	}

	/** Dropdown items of part 1 (null = plain text box); keyed by the part-1 GridField, weakly held */
	private static final Map<GridField, List<WPart1DropdownEditor.Item>> PART1_ITEMS =
			Collections.synchronizedMap(new WeakHashMap<>());

	/** @return the dropdown items of this part-1 field, or null if it is a plain text box */
	public static List<WPart1DropdownEditor.Item> part1Items(GridField part1) {
		return PART1_ITEMS.get(part1);
	}

	/**
	 * Raw-display items for an ordinary Table-reference field: label = display column exactly as stored,
	 * ordered by it (or by AD_Ref_Table.OrderByClause). The core lookup wraps a column typed as number in
	 * TO_CHAR, which turns the text "01" into "1" and sorts "1","10","11",..,"2".
	 *
	 * @return null if this cannot be done without changing the rows shown (not a Table reference, key not
	 *         an *_ID column, validation rule on the field) or on any load problem: keep the standard editor
	 */
	public static List<WPart1DropdownEditor.Item> rawTableItems(GridField field) {
		GridFieldVO vo = field.getVO();
		if (!Util.isEmpty(vo.ValidationCode, true)) {
			log.warning(field.getColumnName() + ": has a validation rule - using the standard editor");
			return null;
		}
		List<WPart1DropdownEditor.Item> items = loadTableItems(field.getColumnName(), vo);
		if (items == null)
			return null;
		for (WPart1DropdownEditor.Item item : items) {
			if (item.key() == null || !item.key().matches("\\d{1,9}")) {
				log.warning(field.getColumnName() + ": non-integer key '" + item.key() + "' - using the standard editor");
				return null;
			}
		}
		return items;
	}

	/**
	 * FIX 2: items for a part-1 column that is a Table reference (AD_Reference_ID 18), built from the
	 * AD_Ref_Table row of the field's OWN AD_Reference_Value_ID, following MLookupFactory.getLookup_Table:
	 * WHERE = AD_Ref_Table.WhereClause (context parsed), ORDER BY = OrderByClause else the display column,
	 * IsValueDisplayed = Y -> label "Value" + IDENTIFIER_SEPARATOR + display, MRole access SQL
	 * (fully qualified, read-only). Key and label are read with getString (exactly as stored).
	 * Never throws: any problem logs a WARNING and returns null (FIX 1 text box).
	 */
	private static List<WPart1DropdownEditor.Item> loadTableItems(String fieldName, GridFieldVO vo) {
		if (vo.displayType != DisplayType.Table || vo.AD_Reference_Value_ID <= 0)
			return null;
		String sql = null;
		try {
			String sql0 = "SELECT t.TableName, ck.ColumnName, cd.ColumnName, rt.IsValueDisplayed, "
					+ "rt.WhereClause, rt.OrderByClause, cd.ColumnSQL, rt.DisplaySQL "
					+ "FROM AD_Ref_Table rt"
					+ " INNER JOIN AD_Table t ON (rt.AD_Table_ID=t.AD_Table_ID)"
					+ " INNER JOIN AD_Column ck ON (rt.AD_Key=ck.AD_Column_ID)"
					+ " INNER JOIN AD_Column cd ON (rt.AD_Display=cd.AD_Column_ID) "
					+ "WHERE rt.AD_Reference_ID=? AND rt.IsActive='Y' AND t.IsActive='Y'";
			String table, key, display, where, orderBy;
			boolean valueDisplayed;
			try (PreparedStatement pstmt = DB.prepareStatement(sql0, null)) {
				pstmt.setInt(1, vo.AD_Reference_Value_ID);
				try (ResultSet rs = pstmt.executeQuery()) {
					if (!rs.next()) {
						log.warning(fieldName + ": no AD_Ref_Table for part 1 reference "
								+ vo.AD_Reference_Value_ID + " - using plain text box");
						return null;
					}
					table = rs.getString(1);
					key = rs.getString(2);
					display = rs.getString(3);
					valueDisplayed = "Y".equals(rs.getString(4));
					where = rs.getString(5);
					orderBy = rs.getString(6);
					if (!Util.isEmpty(rs.getString(7), true) || !Util.isEmpty(rs.getString(8), true)) {
						log.warning(fieldName + ": part 1 reference " + vo.AD_Reference_Value_ID
								+ " uses ColumnSQL/DisplaySQL (not supported) - using plain text box");
						return null;
					}
				}
			}
			StringBuilder label = new StringBuilder();
			if (valueDisplayed) {
				String sep = MSysConfig.getValue(MSysConfig.IDENTIFIER_SEPARATOR, "_",
						Env.getAD_Client_ID(vo.ctx));
				label.append("NVL(").append(table).append(".Value,'-1') || '")
						.append(sep.replace("'", "''")).append("' || ");
			}
			label.append(table).append(".").append(display);
			StringBuilder q = new StringBuilder("SELECT ").append(table).append(".").append(key).append(", ")
					.append(label).append(" FROM ").append(table)
					.append(" WHERE ").append(table).append(".IsActive='Y'");
			List<Object> params = new ArrayList<>();
			if (!Util.isEmpty(where, true)) {
				String parsed = Env.parseContextForSql(vo.ctx, vo.WindowNo, where, false, params);
				if (Util.isEmpty(parsed, true))
					throw new IllegalStateException("Could not resolve WhereClause: " + where);
				q.append(" AND (").append(parsed).append(")");
			}
			q.append(" ORDER BY ");
			if (!Util.isEmpty(orderBy, true))
				q.append(orderBy);
			else
				q.append(table).append(".").append(display);
			sql = MRole.getDefault(vo.ctx, false).addAccessSQL(q.toString(), table,
					MRole.SQL_FULLYQUALIFIED, MRole.SQL_RO);
			List<WPart1DropdownEditor.Item> result = new ArrayList<>();
			try (PreparedStatement pstmt = DB.prepareStatement(sql, null)) {
				if (!params.isEmpty())
					DB.setParameters(pstmt, params);
				try (ResultSet rs = pstmt.executeQuery()) {
					while (rs.next())
						result.add(new WPart1DropdownEditor.Item(rs.getString(1), rs.getString(2)));
				}
			}
			if (log.isLoggable(Level.CONFIG))
				log.config(fieldName + ": part 1 dropdown " + table + "." + key + " (" + result.size() + " items)");
			return result;
		} catch (Throwable e) {
			log.log(Level.WARNING, fieldName + ": part 1 dropdown could not be loaded - using plain text box. SQL="
					+ sql, e);
			return null;
		}
	}

	/**
	 * Same tab's AD_Field_v / AD_Field_vt row (language aware); create() = defaults + user customization.
	 * The tab SQL is WRAPPED (not string-patched) so the column filter can never be silently dropped.
	 * Bind order: 1 = AD_Tab_ID (inside GridFieldVO.getSQL), 2 = column name (outer filter).
	 */
	private static GridFieldVO fromField(GridFieldVO pvo, Properties ctx, String columnName) {
		String sql = "SELECT * FROM (" + GridFieldVO.getSQL(ctx) + ") x WHERE UPPER(x.ColumnName)=UPPER(?)";
		try (PreparedStatement pstmt = DB.prepareStatement(sql, null)) {
			pstmt.setInt(1, pvo.AD_Tab_ID);
			pstmt.setString(2, columnName);
			try (ResultSet rs = pstmt.executeQuery()) {
				if (rs.next())
					return GridFieldVO.create(ctx, pvo.WindowNo, pvo.TabNo,
							pvo.AD_Window_ID, pvo.AD_Tab_ID, false, rs);
			}
		} catch (Exception e) {
			log.log(Level.WARNING, "AD_Field_v lookup failed for " + columnName, e);
		}
		return null;
	}

	/** Fallback: AD_Column of the same table when the tab has no (visible-to-role) field for it */
	private static GridFieldVO fromColumn(GridFieldVO pvo, Properties ctx, String columnName) {
		String sql = "SELECT c.AD_Column_ID, c.ColumnName, c.Name, c.AD_Reference_ID, "
				+ "c.AD_Reference_Value_ID, v.Code "
				+ "FROM AD_Column c LEFT JOIN AD_Val_Rule v ON v.AD_Val_Rule_ID=c.AD_Val_Rule_ID "
				+ "WHERE c.AD_Table_ID=? AND UPPER(c.ColumnName)=UPPER(?) AND c.IsActive='Y'";
		try (PreparedStatement pstmt = DB.prepareStatement(sql, null)) {
			pstmt.setInt(1, pvo.AD_Table_ID);
			pstmt.setString(2, columnName);
			try (ResultSet rs = pstmt.executeQuery()) {
				if (rs.next()) {
					// 14-arg overload: ctx, WindowNo, TabNo, WindowIDOfPanel, infoWindowID,
					// AD_Column_ID, ColumnName, Name, AD_Reference_ID, AD_Reference_Value_ID,
					// IsMandatory, IsEncrypted, Placeholder, EntityType
					GridFieldVO vo = GridFieldVO.createParameter(ctx, pvo.WindowNo, pvo.TabNo,
							pvo.AD_Window_ID, 0,
							rs.getInt(1), rs.getString(2), rs.getString(3), rs.getInt(4), rs.getInt(5),
							false, false, null, null);
					vo.AD_Table_ID = pvo.AD_Table_ID;
					vo.ValidationCode = rs.getString(6);
					return vo;
				}
			}
		} catch (Exception e) {
			log.log(Level.WARNING, "AD_Column lookup failed for " + columnName, e);
		}
		return null;
	}
}
