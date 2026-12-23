package com.lesco.process.callout.cs;

import java.util.*;
import java.sql.*;
import java.math.*;

import org.compiere.util.*;
import org.compiere.model.*;
import com.lesco.process.util.GridTabUtil;
import com.lesco.process.util.PblDocument;

public class SelectTabCallouts extends CalloutEngine {

	PblDocument doc_userData = new PblDocument();
	// ################################################################################//
	// ///////////**************** Hide Tab Callout
	// ****************/////////////
	// ###############################################################################//

	public String pbl_str_hideTab(Properties p_ctx, int p_int_WindowNo,
			GridTab p_grdTab_mTab, GridField p_grdFld_mField, Object p_obj_value) {
		System.out.println("@{}{}{}{}{}}{}{} Hide Tab call out ::" + p_obj_value);
		if (p_obj_value == null) {
			return "";

		}// end if
		try {
			int header_id = Integer.parseInt(p_grdTab_mTab.getValue(
					"CU_NAMECONTACTS_DETAIL_ID").toString());
			System.out.println("header_id:  " + header_id);

			double CustomerID = 0;
			int ConnectionType = 0;
			int int_WE = 0;
			String Catagory = p_grdTab_mTab.getValue("CATEGORY_LIST")
					.toString();
			System.out.println("Catagory:  " + Catagory);
			Statement stm = DB.createStatement();

			String query = "";

			query = "select CUSTOMERID from CU_NAMECONTACTS_DETAIL where CU_NAMECONTACTS_DETAIL_ID = "
					+ header_id + "";
			System.out.println("Query  :" + query);
			ResultSet rs = stm.executeQuery(query);
			System.out.println("Query executed :");

			if (rs.next()) {
				CustomerID = Integer.parseInt(rs.getString(1));
				System.out.println("@@@@@@@@@@@@\tCustomerID = " + CustomerID);
			}
			query = "select CUST_CONNECTIONTYPE from tbl_md_customers where CUST_ID = "
					+ CustomerID + "";
			System.out.println("Query  :" + query);
			ResultSet rst = stm.executeQuery(query);
			System.out.println("Query executed :");

			if (rst.next()) {
				ConnectionType = Integer.parseInt(rst.getString(1));
				System.out.println("@@@@@@@@@@@@\tConnectionType = "
						+ ConnectionType);
			}
			query = "update CP_CATEGORY set CATEGORY_LIST = '"
					+ Catagory
					+ "',CONNECTION_TYPE = "
					+ ConnectionType
					+ ", "
					+ " SALESTAX=0,GST=0,ELECTRICITY_DUTY=0,NJSURCHARGE=0,METER_RENT=0,GSTSUBSIDY=0, "
					+ " SERVICE_RENT=0,VARIABLE_CHARGES=0,FIXED_CHARGES=0,LPFPANELTY=0,SEASONAL_CHARGES=0, "
					+ " WHITAX=0,LPSURCHARGE=0,SALESTAX_TB=0,GST_TB=0,ELECTRICITY_DUTY_TB=0,NJSURCHARGE_TB=0, "
					+ " METER_RENT_TB=0,GSTSUBSIDY_TB=0,SERVICE_RENT_TB=0,VARIABLE_CHARGES_TB=0,FIXED_CHARGES_TB=0, "
					+ " LPFPANELTY_TB=0,SEASONAL_CHARGES_TB=0,WHITAX_TB=0,LPSURCHARGE_TB=0,SALESTAX_ADJ=0,GST_ADJ=0, "
					+ " ELECTRICITY_DUTY_ADJ=0,NJSURCHARGE_ADJ=0,METER_RENT_ADJ=0,GSTSUBSIDY_ADJ=0,SERVICE_RENT_ADJ=0, "
					+ " VARIABLE_CHARGES_ADJ=0,FIXED_CHARGES_ADJ=0,LPFPANELTY_ADJ=0,SEASONAL_CHARGES_ADJ=0,WHITAX_ADJ=0, "
					+ " LPSURCHARGE_ADJ=0,TOTAL_ADJUSTMENT=0,VARIABLE_TB=0,FIXED_TB=0,VARIABLE_ADJ=0,FIXED_ADJ=0,EMPTY=0, "
					+ " VARIABLE=0,FIXED=0,FLAG_RO=0,EQ_SURCHARGE=0,EITTAX_ADJ=0,F_TAX=0,ADV_IT=0,ST_RETAILER=0,IT_STEALMELTERS=0, "
					+ " DSSUR=0,UOFSUR=0,FCSUR=0,TRSUR=0,AGR_TARIFF_SUBSIDY=0,AGR_FIXCHARGE_SUBSIDY=0,AGR_GST_SUBSIDY=0,REBATE=0"
					+ " where CU_NAMECONTACTS_DETAIL_ID=" + header_id + "";
			stm.executeUpdate(query);
			GridTabUtil.refreshTab(p_grdTab_mTab, 3);

			query = "update CP_TOTALUNITS set CONNECTION_TYPE = "
					+ ConnectionType
					+ ", TOTAL_UNIT_ADJUSTED=0,UNITS_CHARGED=0,  UNITS_ADJUSTED_OFFPEAK_KWH = 0,  UNITS_ADJUSTED_PEAK_KWH = 0,  UNITS_CHARGED_OFFPEAK_KWH = 0,  UNITS_CHARGED_PEAK_KWH = 0,  UNITS_ADJUSTED_OFFPEAK_KVARH = 0,  UNITS_ADJUSTED_OFFPEAK_MDI = 0,  UNITS_ADJUSTED_PEAK_KVARH = 0,  UNITS_ADJUSTED_PEAK_MDI = 0,  UNITS_CHARGED_OFFPEAK_KVARH = 0,  UNITS_CHARGED_OFFPEAK_MDI = 0,  UNITS_CHARGED_PEAK_KVARH = 0,  UNITS_CHARGED_PEAK_MDI = 0 ,NOOFMONTHS = 0, BILLING_MONTH = null,CALCULATE_ADJUSTMENTS = 'Y' "
					+ " where CU_NAMECONTACTS_DETAIL_ID=" + header_id + "";
			stm.executeUpdate(query);
			GridTabUtil.refreshTab(p_grdTab_mTab, 6);

			if (ConnectionType == 1) {
				query = "update CP_CATEGORY set SALESTAX_ADJ = 0,SEASONAL_CHARGES_ADJ = 0,LPFPANELTY_ADJ = 0 where CU_NAMECONTACTS_DETAIL_ID="
						+ header_id + "";
				stm.executeUpdate(query);
				GridTabUtil.refreshTab(p_grdTab_mTab, 3);
			}
			if (Catagory.equalsIgnoreCase("A")) {
				System.out.println("@{}{}{}{}{}}{} Hide Tab call out :");
				GridTabUtil.dynamicDisplayTab(p_grdTab_mTab, 4, 30);
				GridTabUtil.dynamicDisplayTab(p_grdTab_mTab, 40, 5);
				GridTabUtil.dynamicDisplayTab(p_grdTab_mTab, 50, 6);

				System.out
						.println("p_grdTab_mTab is ...... BY Najib Ullah 2019-07-27       "
								+ p_grdTab_mTab);
				System.out
						.println("p_grdTab_mTab is ...... BY Najib Ullah 2019-07-27       "
								+ p_grdTab_mTab);

				System.out
						.println("@{}{}{}{}{}}{} CP_CURRENTMETERINFO updated :\n");
				// GridTabUtil.refreshTab(p_grdTab_mTab, 4);
				// GridTabUtil.refreshTab(p_grdTab_mTab, 5);

				query = "update CP_TOTALUNITS set flag = 0 where CU_NAMECONTACTS_DETAIL_ID="
						+ header_id + "";
				stm.executeUpdate(query);
				GridTabUtil.refreshTab(p_grdTab_mTab, 6);
				// ----------------------------
				int flag = 0;
				p_grdTab_mTab.setValue("FLAG_RO", (double) flag);
				System.out.println("@@@@@@@@@@@@@@@@ flag_Ro==============0:");

			} else if (Catagory.equalsIgnoreCase("B")
					|| Catagory.equalsIgnoreCase("R")
					|| Catagory.equalsIgnoreCase("P")) {
				System.out
						.println("@{}{}{}{}{}}{} Hide Tab Sub Division call out :");
				GridTabUtil.dynamicDisplayTab(p_grdTab_mTab, 4, 30);
				GridTabUtil.dynamicDisplayTab(p_grdTab_mTab, 5, 40);
				GridTabUtil.dynamicDisplayTab(p_grdTab_mTab, 6, 50);

				System.out
						.println("@{}{}{}{}{}}{} CP_CURRENTMETERINFO deleted :");

				query = "update CP_TOTALUNITS set flag = 1,TOTAL_UNIT_ADJUSTED=0,UNITS_CHARGED=0,  UNITS_ADJUSTED_OFFPEAK_KWH = 0,  UNITS_ADJUSTED_PEAK_KWH = 0,  UNITS_CHARGED_OFFPEAK_KWH = 0,  UNITS_CHARGED_PEAK_KWH = 0,  UNITS_ADJUSTED_OFFPEAK_KVARH = 0,  UNITS_ADJUSTED_OFFPEAK_MDI = 0,  UNITS_ADJUSTED_PEAK_KVARH = 0,  UNITS_ADJUSTED_PEAK_MDI = 0,  UNITS_CHARGED_OFFPEAK_KVARH = 0,  UNITS_CHARGED_OFFPEAK_MDI = 0,  UNITS_CHARGED_PEAK_KVARH = 0,  UNITS_CHARGED_PEAK_MDI = 0 where CU_NAMECONTACTS_DETAIL_ID="
						+ header_id + "";
				stm.executeUpdate(query);
				GridTabUtil.refreshTab(p_grdTab_mTab, 6);
				// ----------------------------
				int flag = 1;
				p_grdTab_mTab.setValue("FLAG_RO", (double) flag);
				System.out.println("@@@@@@@@@@@@@@@@ flag_Ro==============1:");
			} else if (Catagory.equalsIgnoreCase("C")
					|| Catagory.equalsIgnoreCase("D")
					|| Catagory.equalsIgnoreCase("E")
					|| Catagory.equalsIgnoreCase("F")
					|| Catagory.equalsIgnoreCase("G")) {
				System.out
						.println("@{}{}{}{}{}}{} Hide Tab Sub Division call out :");
				GridTabUtil.dynamicDisplayTab(p_grdTab_mTab, 4, 50);
				GridTabUtil.dynamicDisplayTab(p_grdTab_mTab, 5, 60);
				GridTabUtil.dynamicDisplayTab(p_grdTab_mTab, 70, 6);

				System.out
						.println("@{}{}{}{}{}}{} CP_CURRENTMETERINFO deleted :");

				query = "update CP_TOTALUNITS set flag = 1 where CU_NAMECONTACTS_DETAIL_ID="
						+ header_id + "";
				stm.executeUpdate(query);
				GridTabUtil.refreshTab(p_grdTab_mTab, 6);
				// ----------------------------
				int flag = 0;
				p_grdTab_mTab.setValue("FLAG_RO", (double) flag);
				System.out.println("@@@@@@@@@@@@@@@@ flag_Ro==============0:");
			} else if (Catagory.equalsIgnoreCase("W")) {
				System.out
						.println("@{}{}{}{}{}}{} Hide Tab Sub Division call out :");
				// GridTabUtil.dynamicDisplayTab(p_grdTab_mTab, 30,4);
				// GridTabUtil.dynamicDisplayTab(p_grdTab_mTab, 5,40);
				// GridTabUtil.dynamicDisplayTab(p_grdTab_mTab, 6,50);

				query = "select CUST_ISWAPDAEMPLOYEE from TBL_MD_CUSTOMERS where CUST_ID = "
						+ CustomerID + "";
				System.out.println("Query  :" + query);
				ResultSet rstm = stm.executeQuery(query);
				System.out.println("Query executed :");

				if (rstm.next()) {
					int_WE = rstm.getInt(1);
					System.out.println("@@@@@@@@@@@@\tint_WE = " + int_WE);
				}

				if (int_WE == 0) {
					// ADialog.error(1,null,"This Customer is not a Wapda Employee!");
					return "This Customer is not a Wapda Employee!";
				} else if (int_WE == 1) {
					GridTabUtil.dynamicDisplayTab(p_grdTab_mTab, 30, 4);
					GridTabUtil.dynamicDisplayTab(p_grdTab_mTab, 5, 40);
					GridTabUtil.dynamicDisplayTab(p_grdTab_mTab, 6, 50);

					query = "update CP_WAPDAEMPLOYEE set OFFICE_CODE = (select WCD_CODE FROM TBL_MD_WAPDACOMPANYDEPTCODES inner join TBL_MD_WAPDAEMPLOYEE on WE_WDC_ID_REF = WCD_ID where WE_CUST_ID_REF="
							+ CustomerID
							+ ") where CU_NAMECONTACTS_DETAIL_ID="
							+ header_id + "";
					stm.executeUpdate(query);
					GridTabUtil.refreshTab(p_grdTab_mTab, 4);

					query = "update CP_TOTALUNITS set flag = 1 where CU_NAMECONTACTS_DETAIL_ID="
							+ header_id + "";
					stm.executeUpdate(query);
					GridTabUtil.refreshTab(p_grdTab_mTab, 6);
					// ----------------------------
					int flag = 1;
					p_grdTab_mTab.setValue("FLAG_RO", (double) flag);
					System.out
							.println("@@@@@@@@@@@@@@@@ flag_Ro==============1:");
				}

				// System.out.println("@{}{}{}{}{}}{} CP_CURRENTMETERINFO deleted :");
				//
				// query="update CP_TOTALUNITS set flag = 1 where CU_NAMECONTACTS_DETAIL_ID="+header_id+"";
				// ResultSet rst=stm.executeQuery(query);
				// GridTabUtil.refreshTab(p_grdTab_mTab, 6);
				// //----------------------------
				// int flag = 1;
				// p_grdTab_mTab.setValue("FLAG_RO",(double)flag);
				// System.out.println("@@@@@@@@@@@@@@@@ flag_Ro==============1:");
			}
		} catch (Exception e) {
			e.printStackTrace();
			return "";
		}

		// GridTabUtil.refreshTab(p_grdTab_mTab, 4);
		// GridTabUtil.refreshTab(p_grdTab_mTab, 5);
		return "";
	}// end of method

	// ################################################################################//
	// ///////////**************** Total Units Adjusted Callout
	// ****************/////////////
	// ###############################################################################//

	public String pbl_str_totalUnitsAdjusted(Properties p_ctx,
			int p_int_WindowNo, GridTab p_grdTab_mTab,
			GridField p_grdFld_mField, Object p_obj_value) {
		System.out.println("@{}{}{}{}{}}{} Total Units Adjusted call out :"
				+ p_obj_value);
		if (p_obj_value == null) {
			return "";

		}// end if
		try {
			// p_grdTab_mTab.dataSave();

			int header_id = Integer.parseInt(p_grdTab_mTab.getValue(
					"CU_NAMECONTACTS_DETAIL_ID").toString());
			System.out.println("header_id:  " + header_id);
			int tariff = 0;
			int Cust_ID = 0;
			int Conn_Type = 0;
			int TimeSlices = 0;
			String Query = "SELECT distinct trf_code,CUSTOMERID FROM CU_NAMECONTACTS_DETAIL inner join TBL_MD_TARIFFS on TARIFF = TRF_ABBREVIATION WHERE CU_NAMECONTACTS_DETAIL_ID = "
					+ header_id + "";
			System.out.println("Query  :" + Query);
			Statement stm = DB.createStatement();
			ResultSet rst = stm.executeQuery(Query);
			System.out.println("Query executed :");

			if (rst.next()) {
				tariff = rst.getInt(1);
				System.out.println("@@@@@@@@@@@@\t tariff = " + tariff);
				Cust_ID = rst.getInt(2);
				System.out.println("@@@@@@@@@@@@\t Cust_ID = " + Cust_ID);
			}
			String Query1 = "SELECT CUST_CONNECTIONTYPE FROM TBL_MD_CUSTOMERS WHERE CUST_ID = "
					+ Cust_ID + "";
			System.out.println("Query1  :" + Query1);
			ResultSet rslt1 = stm.executeQuery(Query1);
			if (rslt1.next()) {
				Conn_Type = rslt1.getInt(1);
				System.out.println("@@@@@@@@@@@@\t Conn_Type = " + Conn_Type);
			}
			String Query2 = "SELECT TRF_NOOFTIMESLICES FROM tbl_md_tariffs WHERE TRF_CODE = "
					+ tariff + "";
			System.out.println("Query1  :" + Query2);
			ResultSet rs2 = stm.executeQuery(Query2);
			if (rs2.next()) {
				TimeSlices = rs2.getInt(1);
				System.out.println("@@@@@@@@@@@@\t TimeSlices = " + TimeSlices);
			}
			// double
			// unitsCharged=Double.parseDouble(p_grdTab_mTab.getValue("CHANGEDMR").toString());
			// System.out.println("unitsCharged:  "+unitsCharged);

			double unitstobeCharged = Double.parseDouble(p_grdTab_mTab
					.getValue("TOBECHANGEDMR").toString());
			System.out.println("unitstobeCharged:  " + unitstobeCharged);

			double meterRange = Double.parseDouble(p_grdTab_mTab.getValue(
					"METERRANGE").toString());
			System.out.println("meterRange:  " + meterRange);

			double mf = Double.parseDouble(p_grdTab_mTab.getValue(
					"MULTIPLYFACTOR").toString());
			System.out.println("mf:  " + mf);

			int meterStatus = Integer.parseInt(p_grdTab_mTab.getValue(
					"METERSTATUS").toString());
			System.out.println("meterStatus:  " + meterStatus);

			double previousMR = Double.parseDouble(p_grdTab_mTab.getValue(
					"PREVIOUSMR").toString());
			System.out.println("previousMR:  " + previousMR);

			double previousCharged = Double.parseDouble(p_grdTab_mTab.getValue(
					"CHANGEDMR").toString());
			System.out.println("previousCharged:  " + previousCharged);

			double UnitsAdjusted = 0, result = 0;
			double UnitsAdjusted_previous = 0;
			double UnitsAdjusted_present = 0;

			if ((Conn_Type == 1 && meterStatus == 7)
					|| ((Conn_Type == 2 || Conn_Type == 3) && meterStatus == 5)) {
				result = 1;
				for (int i = 0; i < meterRange; i++) {
					result *= 10;
					// Rounding the value of Units Adjustment By AQ 7/2/2015
				}// end of for loop
				UnitsAdjusted_present = ((result - previousMR + unitstobeCharged) * mf);
				System.out.println("#############\t\tUnitsAdjusted_present:"
						+ UnitsAdjusted_present);
				UnitsAdjusted_previous = ((previousCharged - previousMR) * mf);
				System.out.println("#############\t\tUnitsAdjusted_previous:"
						+ UnitsAdjusted_previous);
				UnitsAdjusted = UnitsAdjusted_present - UnitsAdjusted_previous;
				System.out.println("#############\t\tUnitsAdjusted:"
						+ UnitsAdjusted);
				p_grdTab_mTab.setValue("UNITSADJUSTED",
						String.valueOf(Math.round(UnitsAdjusted))); // LESCO: UnsignedNumNew (10001689) is a text field in iDempiere; a Double failed the save
				System.out.println("Units Adjusted:" + UnitsAdjusted);

			}// end of if
				// Rounding the value of Units Adjustment By AQ 7/2/2015
			else {
				UnitsAdjusted_present = (unitstobeCharged - previousMR) * mf;
				System.out.println("#############\t\tUnitsAdjusted_present:"
						+ UnitsAdjusted_present);
				UnitsAdjusted_previous = (previousCharged - previousMR) * mf;
				System.out.println("#############\t\tUnitsAdjusted_previous:"
						+ UnitsAdjusted_previous);
				UnitsAdjusted = UnitsAdjusted_present - UnitsAdjusted_previous;
				System.out.println("#############\t\tUnitsAdjusted:"
						+ UnitsAdjusted);
				p_grdTab_mTab.setValue("UNITSADJUSTED",
						String.valueOf(Math.round(UnitsAdjusted))); // LESCO: UnsignedNumNew (10001689) is a text field in iDempiere; a Double failed the save
				System.out.println("units Adjusted: " + UnitsAdjusted);
			}// end else

			// p_grdTab_mTab.setValue("UNITSADJUSTED",(double)UnitsAdjusted);

			double totalUnitsAdjusted = 0;
			double unitsAdjustedOffPeak_KWH = 0;
			double unitsAdjustedOffPeak_KVARH = 0;
			double unitsAdjustedOffPeak_MDI = 0;
			double unitsAdjustedPeak_KWH = 0;
			double unitsAdjustedPeak_KVARH = 0;
			double unitsAdjustedPeak_MDI = 0;
			p_grdTab_mTab.dataSave(false);

			if (tariff == 53 || tariff == 47 || tariff == 48) {
				String query = "select sum(UNITSADJUSTED) from CP_CURRENTMETERINFO where SETNO != 1 AND METERTYPE = 1 AND CU_NAMECONTACTS_DETAIL_ID="
						+ header_id + "";
				System.out.println("Query  :" + query);
				ResultSet rs = stm.executeQuery(query);
				System.out.println("Query executed :");

				if (rs.next()) {
					unitsAdjustedOffPeak_KWH = rs.getInt(1);
					System.out
							.println("@@@@@@@@@@@@\tunitsAdjustedOffPeak_KWH = "
									+ unitsAdjustedOffPeak_KWH);
				}

				query = "select sum(UNITSADJUSTED) from CP_CURRENTMETERINFO where SETNO != 1 AND METERTYPE = 2 AND CU_NAMECONTACTS_DETAIL_ID="
						+ header_id + "";
				System.out.println("Query  :" + query);
				rs = stm.executeQuery(query);
				System.out.println("Query executed :");

				if (rs.next()) {
					unitsAdjustedOffPeak_KVARH = rs.getInt(1);
					System.out
							.println("@@@@@@@@@@@@\tunitsAdjustedOffPeak_KVARH = "
									+ unitsAdjustedOffPeak_KVARH);
				}

				query = "select sum(UNITSADJUSTED) from CP_CURRENTMETERINFO where SETNO != 1 AND METERTYPE = 3 AND CU_NAMECONTACTS_DETAIL_ID="
						+ header_id + "";
				System.out.println("Query  :" + query);
				rs = stm.executeQuery(query);
				System.out.println("Query executed :");

				if (rs.next()) {
					unitsAdjustedOffPeak_MDI = rs.getInt(1);
					System.out
							.println("@@@@@@@@@@@@\tunitsAdjustedOffPeak_MDI = "
									+ unitsAdjustedOffPeak_MDI);
				}

				query = "select sum(UNITSADJUSTED) from CP_CURRENTMETERINFO where SETNO = 1 AND METERTYPE = 1 AND CU_NAMECONTACTS_DETAIL_ID="
						+ header_id + "";
				System.out.println("Query  :" + query);
				ResultSet rs1 = stm.executeQuery(query);
				System.out.println("Query executed :");

				if (rs1.next()) {
					unitsAdjustedPeak_KWH = rs1.getInt(1);
					System.out
							.println("@@@@@@@@@@@@\t unitsAdjustedPeak_KWH = "
									+ unitsAdjustedPeak_KWH);
				}

				query = "select sum(UNITSADJUSTED) from CP_CURRENTMETERINFO where SETNO = 1 AND METERTYPE = 2 AND CU_NAMECONTACTS_DETAIL_ID="
						+ header_id + "";
				System.out.println("Query  :" + query);
				rs1 = stm.executeQuery(query);
				System.out.println("Query executed :");

				if (rs1.next()) {
					unitsAdjustedPeak_KVARH = rs1.getInt(1);
					System.out
							.println("@@@@@@@@@@@@\t unitsAdjustedPeak_KVARH = "
									+ unitsAdjustedPeak_KVARH);
				}

				query = "select sum(UNITSADJUSTED) from CP_CURRENTMETERINFO where SETNO = 1 AND METERTYPE = 3 AND CU_NAMECONTACTS_DETAIL_ID="
						+ header_id + "";
				System.out.println("Query  :" + query);
				rs1 = stm.executeQuery(query);
				System.out.println("Query executed :");

				if (rs1.next()) {
					unitsAdjustedPeak_MDI = rs1.getInt(1);
					System.out
							.println("@@@@@@@@@@@@\t unitsAdjustedPeak_MDI = "
									+ unitsAdjustedPeak_MDI);
				}
			} else if (TimeSlices == 1) {
				String query = "select sum(UNITSADJUSTED) from CP_CURRENTMETERINFO where METERTYPE = 1 AND CU_NAMECONTACTS_DETAIL_ID="
						+ header_id + "";
				System.out.println("Query  :" + query);
				ResultSet rs = stm.executeQuery(query);
				System.out.println("Query executed :");

				if (rs.next()) {
					unitsAdjustedOffPeak_KWH = rs.getInt(1);
					System.out
							.println("@@@@@@@@@@@@\tunitsAdjustedOffPeak_KWH = "
									+ unitsAdjustedOffPeak_KWH);
				}

				query = "select sum(UNITSADJUSTED) from CP_CURRENTMETERINFO where METERTYPE = 2 AND CU_NAMECONTACTS_DETAIL_ID="
						+ header_id + "";
				System.out.println("Query  :" + query);
				rs = stm.executeQuery(query);
				System.out.println("Query executed :");

				if (rs.next()) {
					unitsAdjustedOffPeak_KVARH = rs.getInt(1);
					System.out
							.println("@@@@@@@@@@@@\tunitsAdjustedOffPeak_KVARH = "
									+ unitsAdjustedOffPeak_KVARH);
				}

				query = "select sum(UNITSADJUSTED) from CP_CURRENTMETERINFO where METERTYPE = 3 AND CU_NAMECONTACTS_DETAIL_ID="
						+ header_id + "";
				System.out.println("Query  :" + query);
				rs = stm.executeQuery(query);
				System.out.println("Query executed :");

				if (rs.next()) {
					unitsAdjustedOffPeak_MDI = rs.getInt(1);
					System.out
							.println("@@@@@@@@@@@@\tunitsAdjustedOffPeak_MDI = "
									+ unitsAdjustedOffPeak_MDI);
				}
			} else {
				String query = "select sum(UNITSADJUSTED) from CP_CURRENTMETERINFO where SETNO != 2 AND METERTYPE = 1 AND CU_NAMECONTACTS_DETAIL_ID="
						+ header_id + "";
				System.out.println("Query  :" + query);
				ResultSet rs = stm.executeQuery(query);
				System.out.println("Query executed :");

				if (rs.next()) {
					unitsAdjustedOffPeak_KWH = rs.getInt(1);
					System.out
							.println("@@@@@@@@@@@@\tunitsAdjustedOffPeak_KWH = "
									+ unitsAdjustedOffPeak_KWH);
				}

				query = "select sum(UNITSADJUSTED) from CP_CURRENTMETERINFO where SETNO != 2 AND METERTYPE = 2 AND CU_NAMECONTACTS_DETAIL_ID="
						+ header_id + "";
				System.out.println("Query  :" + query);
				rs = stm.executeQuery(query);
				System.out.println("Query executed :");

				if (rs.next()) {
					unitsAdjustedOffPeak_KVARH = rs.getInt(1);
					System.out
							.println("@@@@@@@@@@@@\tunitsAdjustedOffPeak_KVARH = "
									+ unitsAdjustedOffPeak_KVARH);
				}

				query = "select sum(UNITSADJUSTED) from CP_CURRENTMETERINFO where SETNO != 2 AND METERTYPE = 3 AND CU_NAMECONTACTS_DETAIL_ID="
						+ header_id + "";
				System.out.println("Query  :" + query);
				rs = stm.executeQuery(query);
				System.out.println("Query executed :");

				if (rs.next()) {
					unitsAdjustedOffPeak_MDI = rs.getInt(1);
					System.out
							.println("@@@@@@@@@@@@\tunitsAdjustedOffPeak_MDI = "
									+ unitsAdjustedOffPeak_MDI);
				}

				query = "select sum(UNITSADJUSTED) from CP_CURRENTMETERINFO where SETNO = 2 AND METERTYPE = 1 AND CU_NAMECONTACTS_DETAIL_ID="
						+ header_id + "";
				System.out.println("Query  :" + query);
				ResultSet rs1 = stm.executeQuery(query);
				System.out.println("Query executed :");

				if (rs1.next()) {
					unitsAdjustedPeak_KWH = rs1.getInt(1);
					System.out
							.println("@@@@@@@@@@@@\t unitsAdjustedPeak_KWH = "
									+ unitsAdjustedPeak_KWH);
				}

				query = "select sum(UNITSADJUSTED) from CP_CURRENTMETERINFO where SETNO = 2 AND METERTYPE = 2 AND CU_NAMECONTACTS_DETAIL_ID="
						+ header_id + "";
				System.out.println("Query  :" + query);
				rs1 = stm.executeQuery(query);
				System.out.println("Query executed :");

				if (rs1.next()) {
					unitsAdjustedPeak_KVARH = rs1.getInt(1);
					System.out
							.println("@@@@@@@@@@@@\t unitsAdjustedPeak_KVARH = "
									+ unitsAdjustedPeak_KVARH);
				}

				query = "select sum(UNITSADJUSTED) from CP_CURRENTMETERINFO where SETNO = 2 AND METERTYPE = 3 AND CU_NAMECONTACTS_DETAIL_ID="
						+ header_id + "";
				System.out.println("Query  :" + query);
				rs1 = stm.executeQuery(query);
				System.out.println("Query executed :");

				if (rs1.next()) {
					unitsAdjustedPeak_MDI = rs1.getInt(1);
					System.out
							.println("@@@@@@@@@@@@\t unitsAdjustedPeak_MDI = "
									+ unitsAdjustedPeak_MDI);
				}
			}
			totalUnitsAdjusted = unitsAdjustedOffPeak_KWH
					+ unitsAdjustedOffPeak_KVARH + unitsAdjustedOffPeak_MDI
					+ unitsAdjustedPeak_KWH + unitsAdjustedPeak_KVARH
					+ unitsAdjustedPeak_MDI;

			Query = "update CP_TOTALUNITS set UNITS_ADJUSTED_OFFPEAK_KWH = "
					+ unitsAdjustedOffPeak_KWH
					+ ", UNITS_ADJUSTED_OFFPEAK_KVARH = "
					+ unitsAdjustedOffPeak_KVARH
					+ ", UNITS_ADJUSTED_OFFPEAK_MDI = "
					+ unitsAdjustedOffPeak_MDI + ", UNITS_ADJUSTED_PEAK_KWH = "
					+ unitsAdjustedPeak_KWH + ", UNITS_ADJUSTED_PEAK_KVARH = "
					+ unitsAdjustedPeak_KVARH + ",UNITS_ADJUSTED_PEAK_MDI = "
					+ unitsAdjustedPeak_MDI + ", TOTAL_UNIT_ADJUSTED = "
					+ totalUnitsAdjusted + " where CU_NAMECONTACTS_DETAIL_ID="
					+ header_id + "";
			stm.executeUpdate(Query);
			// GridTabUtil.refreshTab(p_grdTab_mTab, 5);
		} catch (Exception e) {
			e.printStackTrace();
			return "";
		}
		GridTabUtil.refreshTab(p_grdTab_mTab, 6);
		return "";
	}// end of method

	public String pbl_str_totalUnitsAdjusted_with_metmetering(Properties p_ctx,
			int p_int_WindowNo, GridTab p_grdTab_mTab,
			GridField p_grdFld_mField, Object p_obj_value) {

		System.out
				.println("pbl_str_totalUnitsAdjusted_with_metmetering strting here ........  ");
		System.out.println("@{}{}{}{}{}}{} Total Units Adjusted call out :"
				+ p_obj_value);
		if (p_obj_value == null) {
			return "";

		}// end if
		try {
			// p_grdTab_mTab.dataSave();

			int header_id = Integer.parseInt(p_grdTab_mTab.getValue(
					"CU_NAMECONTACTS_DETAIL_ID").toString());
			System.out.println("header_id:  " + header_id);
			int tariff = 0;
			int Cust_ID = 0;
			int Conn_Type = 0;
			int TimeSlices = 0;
			int int_cta_id = 0;
			String Query = "SELECT distinct trf_code,CUSTOMERID FROM CU_NAMECONTACTS_DETAIL inner join TBL_MD_TARIFFS on TARIFF = TRF_ABBREVIATION WHERE CU_NAMECONTACTS_DETAIL_ID = "
					+ header_id + "";
			System.out.println("Query  :" + Query);
			Statement stm = DB.createStatement();
			ResultSet rst = stm.executeQuery(Query);
			System.out.println("Query executed :");

			if (rst.next()) {
				tariff = rst.getInt(1);
				System.out.println("@@@@@@@@@@@@\t tariff = " + tariff);
				Cust_ID = rst.getInt(2);
				System.out.println("@@@@@@@@@@@@\t Cust_ID = " + Cust_ID);
			}
			String Query1 = "SELECT CUST_CONNECTIONTYPE ,NVL(CUST_CTA_ID_REF,0) AS CUST_CTA_ID_REF  FROM TBL_MD_CUSTOMERS WHERE CUST_ID = "
					+ Cust_ID + "";
			System.out.println("Query1  :" + Query1);
			ResultSet rslt1 = stm.executeQuery(Query1);
			if (rslt1.next()) {
				Conn_Type = rslt1.getInt(1);
				System.out.println("@@@@@@@@@@@@\t Conn_Type = " + Conn_Type);
				int_cta_id = rslt1.getInt(2);
				System.out.println("@@@@@@@@@@@@\t int_cta_id = " + int_cta_id);

			}
			String Query2 = "SELECT TRF_NOOFTIMESLICES FROM tbl_md_tariffs WHERE TRF_CODE = "
					+ tariff + "";
			System.out.println("Query1  :" + Query2);
			ResultSet rs2 = stm.executeQuery(Query2);
			if (rs2.next()) {
				TimeSlices = rs2.getInt(1);
				System.out.println("@@@@@@@@@@@@\t TimeSlices = " + TimeSlices);
			}
			// double
			// unitsCharged=Double.parseDouble(p_grdTab_mTab.getValue("CHANGEDMR").toString());
			// System.out.println("unitsCharged:  "+unitsCharged);

			double unitstobeCharged = Double.parseDouble(p_grdTab_mTab
					.getValue("TOBECHANGEDMR").toString());
			System.out.println("unitstobeCharged:  " + unitstobeCharged);

			double meterRange = Double.parseDouble(p_grdTab_mTab.getValue(
					"METERRANGE").toString());
			System.out.println("meterRange:  " + meterRange);

			double mf = Double.parseDouble(p_grdTab_mTab.getValue(
					"MULTIPLYFACTOR").toString());
			System.out.println("mf:  " + mf);

			int meterStatus = Integer.parseInt(p_grdTab_mTab.getValue(
					"METERSTATUS").toString());
			System.out.println("meterStatus:  " + meterStatus);

			double previousMR = Double.parseDouble(p_grdTab_mTab.getValue(
					"PREVIOUSMR").toString());
			System.out.println("previousMR:  " + previousMR);

			double previousCharged = Double.parseDouble(p_grdTab_mTab.getValue(
					"CHANGEDMR").toString());
			System.out.println("previousCharged:  " + previousCharged);

			double UnitsAdjusted = 0, result = 0;
			double UnitsAdjusted_previous = 0;
			double UnitsAdjusted_present = 0;

			if ((Conn_Type == 1 && meterStatus == 7)
					|| ((Conn_Type == 2 || Conn_Type == 3) && meterStatus == 5)) {
				result = 1;
				for (int i = 0; i < meterRange; i++) {
					result *= 10;
					// Rounding the value of Units Adjustment By AQ 7/2/2015
				}// end of for loop
				UnitsAdjusted_present = ((result - previousMR + unitstobeCharged) * mf);
				System.out.println("#############\t\tUnitsAdjusted_present:"
						+ UnitsAdjusted_present);
				UnitsAdjusted_previous = ((previousCharged - previousMR) * mf);
				System.out.println("#############\t\tUnitsAdjusted_previous:"
						+ UnitsAdjusted_previous);
				UnitsAdjusted = UnitsAdjusted_present - UnitsAdjusted_previous;
				System.out.println("#############\t\tUnitsAdjusted:"
						+ UnitsAdjusted);
				p_grdTab_mTab.setValue("UNITSADJUSTED",
						String.valueOf(Math.round(UnitsAdjusted))); // LESCO: UnsignedNumNew (10001689) is a text field in iDempiere; a Double failed the save
				System.out.println("Units Adjusted:" + UnitsAdjusted);

			}// end of if
				// Rounding the value of Units Adjustment By AQ 7/2/2015
			else {
				UnitsAdjusted_present = (unitstobeCharged - previousMR) * mf;
				System.out.println("#############\t\tUnitsAdjusted_present:"
						+ UnitsAdjusted_present);
				UnitsAdjusted_previous = (previousCharged - previousMR) * mf;
				System.out.println("#############\t\tUnitsAdjusted_previous:"
						+ UnitsAdjusted_previous);
				UnitsAdjusted = UnitsAdjusted_present - UnitsAdjusted_previous;
				System.out.println("#############\t\tUnitsAdjusted:"
						+ UnitsAdjusted);
				p_grdTab_mTab.setValue("UNITSADJUSTED",
						String.valueOf(Math.round(UnitsAdjusted))); // LESCO: UnsignedNumNew (10001689) is a text field in iDempiere; a Double failed the save
				System.out.println("units Adjusted: " + UnitsAdjusted);
			}// end else

			// p_grdTab_mTab.setValue("UNITSADJUSTED",(double)UnitsAdjusted);

			double totalUnitsAdjusted = 0;
			double totalUnitsAdjusted_nm = 0;
			double unitsAdjustedOffPeak_KWH = 0;
			double unitsAdjustedOffPeak_KVARH = 0;
			double unitsAdjustedOffPeak_MDI = 0;
			double unitsAdjustedPeak_KWH = 0;
			double unitsAdjustedPeak_KVARH = 0;
			double unitsAdjustedPeak_MDI = 0;

			// -------- adding for netmetering
			double totalUnitsAdjusted_NM = 0;
			double unitsAdjustedOffPeak_KWH_NM = 0;
			double unitsAdjustedOffPeak_KVARH_NM = 0;
			double unitsAdjustedOffPeak_MDI_NM = 0;
			double unitsAdjustedPeak_KWH_NM = 0;
			double unitsAdjustedPeak_KVARH_NM = 0;
			double unitsAdjustedPeak_MDI_NM = 0;
			String  str_category = "";

			p_grdTab_mTab.dataSave(false);
			if (int_cta_id == 0) {

				System.out.println(" 0 Starting block CTA id is ... "
						+ int_cta_id);

				if (tariff == 53 || tariff == 47) {
					String query = "select sum(UNITSADJUSTED) from CP_CURRENTMETERINFO where SETNO != 1 AND METERTYPE = 1 AND CU_NAMECONTACTS_DETAIL_ID="
							+ header_id + "";
					System.out.println("Query  :" + query);
					ResultSet rs = stm.executeQuery(query);
					System.out.println("Query executed :");

					if (rs.next()) {
						unitsAdjustedOffPeak_KWH = rs.getInt(1);
						System.out
								.println("@@@@@@@@@@@@\tunitsAdjustedOffPeak_KWH = "
										+ unitsAdjustedOffPeak_KWH);
					}

					query = "select sum(UNITSADJUSTED) from CP_CURRENTMETERINFO where SETNO != 1 AND METERTYPE = 2 AND CU_NAMECONTACTS_DETAIL_ID="
							+ header_id + "";
					System.out.println("Query  :" + query);
					rs = stm.executeQuery(query);
					System.out.println("Query executed :");

					if (rs.next()) {
						unitsAdjustedOffPeak_KVARH = rs.getInt(1);
						System.out
								.println("@@@@@@@@@@@@\tunitsAdjustedOffPeak_KVARH = "
										+ unitsAdjustedOffPeak_KVARH);
					}

					query = "select max(UNITSADJUSTED) from CP_CURRENTMETERINFO where SETNO != 1 AND METERTYPE = 3 AND CU_NAMECONTACTS_DETAIL_ID="
							+ header_id + "";
					System.out.println("Query  :" + query);
					rs = stm.executeQuery(query);
					System.out.println("Query executed :");

					if (rs.next()) {
						unitsAdjustedOffPeak_MDI = rs.getInt(1);
						System.out
								.println("@@@@@@@@@@@@\tunitsAdjustedOffPeak_MDI = "
										+ unitsAdjustedOffPeak_MDI);
					}

					query = "select sum(UNITSADJUSTED) from CP_CURRENTMETERINFO where SETNO = 1 AND METERTYPE = 1 AND CU_NAMECONTACTS_DETAIL_ID="
							+ header_id + "";
					System.out.println("Query  :" + query);
					ResultSet rs1 = stm.executeQuery(query);
					System.out.println("Query executed :");

					if (rs1.next()) {
						unitsAdjustedPeak_KWH = rs1.getInt(1);
						System.out
								.println("@@@@@@@@@@@@\t unitsAdjustedPeak_KWH = "
										+ unitsAdjustedPeak_KWH);
					}

					query = "select sum(UNITSADJUSTED) from CP_CURRENTMETERINFO where SETNO = 1 AND METERTYPE = 2 AND CU_NAMECONTACTS_DETAIL_ID="
							+ header_id + "";
					System.out.println("Query  :" + query);
					rs1 = stm.executeQuery(query);
					System.out.println("Query executed :");

					if (rs1.next()) {
						unitsAdjustedPeak_KVARH = rs1.getInt(1);
						System.out
								.println("@@@@@@@@@@@@\t unitsAdjustedPeak_KVARH = "
										+ unitsAdjustedPeak_KVARH);
					}

					query = "select sum(UNITSADJUSTED) from CP_CURRENTMETERINFO where SETNO = 1 AND METERTYPE = 3 AND CU_NAMECONTACTS_DETAIL_ID="
							+ header_id + "";
					System.out.println("Query  :" + query);
					rs1 = stm.executeQuery(query);
					System.out.println("Query executed :");

					if (rs1.next()) {
						unitsAdjustedPeak_MDI = rs1.getInt(1);
						System.out
								.println("@@@@@@@@@@@@\t unitsAdjustedPeak_MDI = "
										+ unitsAdjustedPeak_MDI);
					}
				} else if (TimeSlices == 1) {
					String query = "select sum(UNITSADJUSTED) from CP_CURRENTMETERINFO where METERTYPE = 1 AND CU_NAMECONTACTS_DETAIL_ID="
							+ header_id + "";
					System.out.println("Query  :" + query);
					ResultSet rs = stm.executeQuery(query);
					System.out.println("Query executed :");

					if (rs.next()) {
						unitsAdjustedOffPeak_KWH = rs.getInt(1);
						System.out
								.println("@@@@@@@@@@@@\tunitsAdjustedOffPeak_KWH = "
										+ unitsAdjustedOffPeak_KWH);
					}

					query = "select sum(UNITSADJUSTED) from CP_CURRENTMETERINFO where METERTYPE = 2 AND CU_NAMECONTACTS_DETAIL_ID="
							+ header_id + "";
					System.out.println("Query  :" + query);
					rs = stm.executeQuery(query);
					System.out.println("Query executed :");

					if (rs.next()) {
						unitsAdjustedOffPeak_KVARH = rs.getInt(1);
						System.out
								.println("@@@@@@@@@@@@\tunitsAdjustedOffPeak_KVARH = "
										+ unitsAdjustedOffPeak_KVARH);
					}

					// query="select sum(UNITSADJUSTED) from CP_CURRENTMETERINFO where METERTYPE = 3 AND CU_NAMECONTACTS_DETAIL_ID="+header_id+"";
					query = "select max(UNITSADJUSTED) from CP_CURRENTMETERINFO where METERTYPE = 3 AND CU_NAMECONTACTS_DETAIL_ID="
							+ header_id + "";
					System.out.println("Query  :" + query);
					rs = stm.executeQuery(query);
					System.out.println("Query executed :");
					
					
//					  New coding for cat A calculation 2022-08-30  Not require  bcz change logic some where else 
//					query = "SELECT CATEGORY_LIST fROM CP_CATEGORY WHERE  CU_NAMECONTACTS_DETAIL_ID ="
//							+ header_id + "";
//					System.out.println("Query  :" + query);
//					rs = stm.executeQuery(query);
//					System.out.println("Query executed :");
//
//					if (rs.next()) {
//						str_category = rs.getString(1);
//						System.out
//								.println("@@@@@@@@@@@@\t str_category ==  "
//										+ str_category);
//					}
//					
//					if (str_category.equals("A")){
//						String update_button = "UPDATE CP_BUTTONS SET SUBMIT = 'N' WHERE CU_NAMECONTACTS_DETAIL_ID = "+ header_id +"  " ;		
//						System.out.println("Query executed :: "+ update_button);
//						stm.executeUpdate(update_button);
//						GridTabUtil.refreshTab(p_grdTab_mTab, 9);
//					}
//					
					
					
//					  New coding for cat A calculation 2022-08-30 end here.
					
					
					
					
					

					if (rs.next()) {
						unitsAdjustedOffPeak_MDI = rs.getInt(1);
						System.out
								.println("@@@@@@@@@@@@\tunitsAdjustedOffPeak_MDI = "
										+ unitsAdjustedOffPeak_MDI);
					}
				} else {
					String query = "select sum(UNITSADJUSTED) from CP_CURRENTMETERINFO where SETNO != 2 AND METERTYPE = 1 AND CU_NAMECONTACTS_DETAIL_ID="
							+ header_id + "";
					System.out.println("Query  :" + query);
					ResultSet rs = stm.executeQuery(query);
					System.out.println("Query executed :");

					if (rs.next()) {
						unitsAdjustedOffPeak_KWH = rs.getInt(1);
						System.out
								.println("@@@@@@@@@@@@\tunitsAdjustedOffPeak_KWH = "
										+ unitsAdjustedOffPeak_KWH);
					}

					query = "select sum(UNITSADJUSTED) from CP_CURRENTMETERINFO where SETNO != 2 AND METERTYPE = 2 AND CU_NAMECONTACTS_DETAIL_ID="
							+ header_id + "";
					System.out.println("Query  :" + query);
					rs = stm.executeQuery(query);
					System.out.println("Query executed :");

					if (rs.next()) {
						unitsAdjustedOffPeak_KVARH = rs.getInt(1);
						System.out
								.println("@@@@@@@@@@@@\tunitsAdjustedOffPeak_KVARH = "
										+ unitsAdjustedOffPeak_KVARH);
					}

					query = "select sum(UNITSADJUSTED) from CP_CURRENTMETERINFO where SETNO != 2 AND METERTYPE = 3 AND CU_NAMECONTACTS_DETAIL_ID="
							+ header_id + "";
					System.out.println("Query  :" + query);
					rs = stm.executeQuery(query);
					System.out.println("Query executed :");

					if (rs.next()) {
						unitsAdjustedOffPeak_MDI = rs.getInt(1);
						System.out
								.println("@@@@@@@@@@@@\tunitsAdjustedOffPeak_MDI = "
										+ unitsAdjustedOffPeak_MDI);
					}

					query = "select sum(UNITSADJUSTED) from CP_CURRENTMETERINFO where SETNO = 2 AND METERTYPE = 1 AND CU_NAMECONTACTS_DETAIL_ID="
							+ header_id + "";
					System.out.println("Query  :" + query);
					ResultSet rs1 = stm.executeQuery(query);
					System.out.println("Query executed :");

					if (rs1.next()) {
						unitsAdjustedPeak_KWH = rs1.getInt(1);
						System.out
								.println("@@@@@@@@@@@@\t unitsAdjustedPeak_KWH = "
										+ unitsAdjustedPeak_KWH);
					}

					query = "select sum(UNITSADJUSTED) from CP_CURRENTMETERINFO where SETNO = 2 AND METERTYPE = 2 AND CU_NAMECONTACTS_DETAIL_ID="
							+ header_id + "";
					System.out.println("Query  :" + query);
					rs1 = stm.executeQuery(query);
					System.out.println("Query executed :");

					if (rs1.next()) {
						unitsAdjustedPeak_KVARH = rs1.getInt(1);
						System.out
								.println("@@@@@@@@@@@@\t unitsAdjustedPeak_KVARH = "
										+ unitsAdjustedPeak_KVARH);
					}

					query = "select sum(UNITSADJUSTED) from CP_CURRENTMETERINFO where SETNO = 2 AND METERTYPE = 3 AND CU_NAMECONTACTS_DETAIL_ID="
							+ header_id + "";
					System.out.println("Query  :" + query);
					rs1 = stm.executeQuery(query);
					System.out.println("Query executed :");

					if (rs1.next()) {
						unitsAdjustedPeak_MDI = rs1.getInt(1);
						System.out
								.println("@@@@@@@@@@@@\t unitsAdjustedPeak_MDI = "
										+ unitsAdjustedPeak_MDI);
					}
					
//					  New coding for cat A calculation 2022-08-30   Not require  bcz change logic some where else 
//					query = "SELECT CATEGORY_LIST fROM CP_CATEGORY WHERE  CU_NAMECONTACTS_DETAIL_ID ="
//							+ header_id + "";
//					System.out.println("Query  :" + query);
//					rs1 = stm.executeQuery(query);
//					System.out.println("Query executed :");
//
//					if (rs1.next()) {
//						str_category = rs1.getString(1);
//						System.out
//								.println("@@@@@@@@@@@@\t str_category == "
//										+ str_category);
//					}
//					
//					if (str_category.equals("A")){
//						String update_button = "UPDATE CP_BUTTONS SET SUBMIT = 'N' WHERE CU_NAMECONTACTS_DETAIL_ID = "+ header_id +"  " ;	
//						System.out.println("Query executed :: "+ update_button);
//						stm.executeUpdate(update_button);
//						GridTabUtil.refreshTab(p_grdTab_mTab, 9);
//					}
					
					
					
//					  New coding for cat A calculation 2022-08-30 end here.
					
					
					
				}
				totalUnitsAdjusted = unitsAdjustedOffPeak_KWH
						+ unitsAdjustedPeak_KWH;

				Query = "update CP_TOTALUNITS set  UNITS_ADJUSTED_OFFPEAK_KWH = "
						+ unitsAdjustedOffPeak_KWH
						+ ", UNITS_ADJUSTED_OFFPEAK_KVARH = "
						+ unitsAdjustedOffPeak_KVARH
						+ ", UNITS_ADJUSTED_OFFPEAK_MDI = "
						+ unitsAdjustedOffPeak_MDI
						+ ", UNITS_ADJUSTED_PEAK_KWH = "
						+ unitsAdjustedPeak_KWH
						+ ", UNITS_ADJUSTED_PEAK_KVARH = "
						+ unitsAdjustedPeak_KVARH
						+ ",UNITS_ADJUSTED_PEAK_MDI = "
						+ unitsAdjustedPeak_MDI
						+ ", TOTAL_UNIT_ADJUSTED = "
						+ totalUnitsAdjusted
						+ " where CU_NAMECONTACTS_DETAIL_ID=" + header_id + "";
				stm.executeUpdate(Query);
				//
				// Query="update CP_BUTTONS set SUBMIT  = 'N'  where CU_NAMECONTACTS_DETAIL_ID="+header_id+"";
				// stm.executeUpdate(Query);
				GridTabUtil.refreshTab(p_grdTab_mTab, 7);
				System.out.println("query  1Testing Najib 3..... " + Query);

				// GridTabUtil.refreshTab(p_grdTab_mTab, 5);

			}
			if (int_cta_id == 1) {

				System.out.println(" 1 Starting block CTA id is ... "
						+ int_cta_id);
				System.out.println(" 1 Starting block tariff is ... "
						+ tariff);
				
				
				if (tariff == 53 || tariff == 47) {
					String query = "select sum(UNITSADJUSTED) from CP_CURRENTMETERINFO where SETNO != 1 AND METERTYPE = 1 AND CU_NAMECONTACTS_DETAIL_ID="
							+ header_id + "";
					System.out.println("Query  :" + query);
					ResultSet rs = stm.executeQuery(query);
					System.out.println("Query executed :");

					if (rs.next()) {
						unitsAdjustedOffPeak_KWH = rs.getInt(1);
						System.out
								.println("@@@@@@@@@@@@\tunitsAdjustedOffPeak_KWH = "
										+ unitsAdjustedOffPeak_KWH);
					}

					query = "select sum(UNITSADJUSTED) from CP_CURRENTMETERINFO where SETNO != 1 AND METERTYPE = 2 AND CU_NAMECONTACTS_DETAIL_ID="
							+ header_id + "";
					System.out.println("Query  :" + query);
					rs = stm.executeQuery(query);
					System.out.println("Query executed :");

					if (rs.next()) {
						unitsAdjustedOffPeak_KVARH = rs.getInt(1);
						System.out
								.println("@@@@@@@@@@@@\tunitsAdjustedOffPeak_KVARH = "
										+ unitsAdjustedOffPeak_KVARH);
					}

					query = "select max(UNITSADJUSTED) from CP_CURRENTMETERINFO where SETNO != 1 AND METERTYPE = 3 AND CU_NAMECONTACTS_DETAIL_ID="
							+ header_id + "";
					System.out.println("Query  :" + query);
					rs = stm.executeQuery(query);
					System.out.println("Query executed :");

					if (rs.next()) {
						unitsAdjustedOffPeak_MDI = rs.getInt(1);
						System.out
								.println("@@@@@@@@@@@@\tunitsAdjustedOffPeak_MDI = "
										+ unitsAdjustedOffPeak_MDI);
					}

					query = "select sum(UNITSADJUSTED) from CP_CURRENTMETERINFO where SETNO = 1 AND METERTYPE = 1 AND CU_NAMECONTACTS_DETAIL_ID="
							+ header_id + "";
					System.out.println("Query  :" + query);
					ResultSet rs1 = stm.executeQuery(query);
					System.out.println("Query executed :");

					if (rs1.next()) {
						unitsAdjustedPeak_KWH = rs1.getInt(1);
						System.out
								.println("@@@@@@@@@@@@\t unitsAdjustedPeak_KWH = "
										+ unitsAdjustedPeak_KWH);
					}

					query = "select sum(UNITSADJUSTED) from CP_CURRENTMETERINFO where SETNO = 1 AND METERTYPE = 2 AND CU_NAMECONTACTS_DETAIL_ID="
							+ header_id + "";
					System.out.println("Query  :" + query);
					rs1 = stm.executeQuery(query);
					System.out.println("Query executed :");

					if (rs1.next()) {
						unitsAdjustedPeak_KVARH = rs1.getInt(1);
						System.out
								.println("@@@@@@@@@@@@\t unitsAdjustedPeak_KVARH = "
										+ unitsAdjustedPeak_KVARH);
					}

					query = "select sum(UNITSADJUSTED) from CP_CURRENTMETERINFO where SETNO = 1 AND METERTYPE = 3 AND CU_NAMECONTACTS_DETAIL_ID="
							+ header_id + "";
					System.out.println("Query  :" + query);
					rs1 = stm.executeQuery(query);
					System.out.println("Query executed :");

					if (rs1.next()) {
						unitsAdjustedPeak_MDI = rs1.getInt(1);
						System.out
								.println("@@@@@@@@@@@@\t unitsAdjustedPeak_MDI = "
										+ unitsAdjustedPeak_MDI);
					}
				} else if (TimeSlices == 1) {
					String query = "select sum(UNITSADJUSTED) from CP_CURRENTMETERINFO where SETNO in ( 1,2) AND METERTYPE = 1 AND CU_NAMECONTACTS_DETAIL_ID="
							+ header_id + "";
					System.out.println("Query  :" + query);
					ResultSet rs = stm.executeQuery(query);
					System.out.println("Query executed :");

					if (rs.next()) {
						unitsAdjustedOffPeak_KWH = rs.getInt(1);
						System.out
								.println("@@@@@@@@@@@@\tunitsAdjustedOffPeak_KWH = "
										+ unitsAdjustedOffPeak_KWH);
					}

					query = "select sum(UNITSADJUSTED) from CP_CURRENTMETERINFO where SETNO in ( 1,2) AND METERTYPE = 2 AND CU_NAMECONTACTS_DETAIL_ID="
							+ header_id + "";
					System.out.println("Query  :" + query);
					rs = stm.executeQuery(query);
					System.out.println("Query executed :");

					if (rs.next()) {
						unitsAdjustedOffPeak_KVARH = rs.getInt(1);
						System.out
								.println("@@@@@@@@@@@@\tunitsAdjustedOffPeak_KVARH = "
										+ unitsAdjustedOffPeak_KVARH);
					}

					// query="select sum(UNITSADJUSTED) from CP_CURRENTMETERINFO where METERTYPE = 3 AND CU_NAMECONTACTS_DETAIL_ID="+header_id+"";
					query = "select max(UNITSADJUSTED) from CP_CURRENTMETERINFO where SETNO in ( 1,2) AND METERTYPE = 3 AND CU_NAMECONTACTS_DETAIL_ID="
							+ header_id + "";
					System.out.println("Query  :" + query);
					rs = stm.executeQuery(query);
					System.out.println("Query executed :");

					if (rs.next()) {
						unitsAdjustedOffPeak_MDI = rs.getInt(1);
						System.out
								.println("@@@@@@@@@@@@\tunitsAdjustedOffPeak_MDI = "
										+ unitsAdjustedOffPeak_MDI);
					}
					
//					--------------  time slice 1  for NetMetering case
					
					query = "select NVL(sum(UNITSADJUSTED) ,0) from CP_CURRENTMETERINFO where SETNO in ( 3,4) AND METERTYPE = 1 AND CU_NAMECONTACTS_DETAIL_ID="
							+ header_id + "";
					System.out.println("Query  :" + query);
					ResultSet rs3 = stm.executeQuery(query);
					System.out.println("Query executed :");
					if (rs3.next()) {
						unitsAdjustedOffPeak_KWH_NM = rs3.getInt(1);
						System.out
								.println("@@@@@@@@@@@@ .. unitsAdjustedOffPeak_KWH_NM = "
										+ unitsAdjustedOffPeak_KWH_NM);
					}

					System.out.println(" Printed up to here  ,......    ");

					query = "select NVL(sum(UNITSADJUSTED) ,0) from CP_CURRENTMETERINFO where SETNO in ( 3,4) AND METERTYPE = 2 AND CU_NAMECONTACTS_DETAIL_ID="
							+ header_id + "";
					System.out.println("Query  :" + query);
					rs = stm.executeQuery(query);
					System.out.println("Query executed :");

					if (rs3.next()) {
						unitsAdjustedOffPeak_KVARH_NM = rs3.getInt(1);
						System.out
								.println("@@@@@@@@@@@@\tunitsAdjustedOffPeak_KVARH = "
										+ unitsAdjustedOffPeak_KVARH_NM);
					}

					query = "select NVL(sum(UNITSADJUSTED) ,0) from CP_CURRENTMETERINFO where SETNO in ( 3,4) AND METERTYPE = 3 AND CU_NAMECONTACTS_DETAIL_ID="
							+ header_id + "";
					System.out.println("Query  :" + query);
					rs = stm.executeQuery(query);
					System.out.println("Query executed : ");

					if (rs3.next()) {
						unitsAdjustedOffPeak_MDI_NM = rs3.getInt(1);
						System.out
								.println("@@@@@@@@@@@@\tunitsAdjustedOffPeak_MDI = "
										+ unitsAdjustedOffPeak_MDI_NM);
					}
					
					
					
//					--------- time slice 1  for NetMetering case  end here....  
					
					
				} else {
					String query = "select  NVL(sum(UNITSADJUSTED) ,0) from CP_CURRENTMETERINFO where SETNO = 1 AND METERTYPE = 1 AND CU_NAMECONTACTS_DETAIL_ID="
							+ header_id + "";
					System.out.println("Query  :" + query);
					ResultSet rs = stm.executeQuery(query);
					System.out.println("Query executed :");
					if (rs.next()) {
						unitsAdjustedOffPeak_KWH = rs.getInt(1);
						System.out
								.println("@@@@@@@@@@@@ unitsAdjustedOffPeak_KWH 1 = "
										+ unitsAdjustedOffPeak_KWH);
					}

					query = "select NVL(sum(UNITSADJUSTED) ,0) from CP_CURRENTMETERINFO where SETNO = 1 AND METERTYPE = 2 AND CU_NAMECONTACTS_DETAIL_ID="
							+ header_id + "";
					System.out.println("Query  :" + query);
					rs = stm.executeQuery(query);
					System.out.println("Query executed :");

					if (rs.next()) {
						unitsAdjustedOffPeak_KVARH = rs.getInt(1);
						System.out
								.println("@@@@@@@@@@@@\tunitsAdjustedOffPeak_KVARH = "
										+ unitsAdjustedOffPeak_KVARH);
					}

					query = "select NVL(sum(UNITSADJUSTED) ,0) from CP_CURRENTMETERINFO where SETNO = 1 AND METERTYPE = 3 AND CU_NAMECONTACTS_DETAIL_ID="
							+ header_id + "";
					System.out.println("Query  :" + query);
					rs = stm.executeQuery(query);
					System.out.println("Query executed :");

					if (rs.next()) {
						unitsAdjustedOffPeak_MDI = rs.getInt(1);
						System.out
								.println("@@@@@@@@@@@@\tunitsAdjustedOffPeak_MDI = "
										+ unitsAdjustedOffPeak_MDI);
					}

					query = "select NVL(sum(UNITSADJUSTED) ,0) from CP_CURRENTMETERINFO where SETNO = 2 AND METERTYPE = 1 AND CU_NAMECONTACTS_DETAIL_ID="
							+ header_id + "";
					System.out.println("Query  :" + query);
					ResultSet rs1 = stm.executeQuery(query);
					System.out.println("Query executed :");

					if (rs1.next()) {
						unitsAdjustedPeak_KWH = rs1.getInt(1);
						System.out
								.println("@@@@@@@@@@@@\t unitsAdjustedPeak_KWH = "
										+ unitsAdjustedPeak_KWH);
					}

					query = "select NVL(sum(UNITSADJUSTED) ,0) from CP_CURRENTMETERINFO where SETNO = 2 AND METERTYPE = 2 AND CU_NAMECONTACTS_DETAIL_ID="
							+ header_id + "";
					System.out.println("Query  :" + query);
					rs1 = stm.executeQuery(query);
					System.out.println("Query executed :");

					if (rs1.next()) {
						unitsAdjustedPeak_KVARH = rs1.getInt(1);
						System.out
								.println("@@@@@@@@@@@@\t unitsAdjustedPeak_KVARH = "
										+ unitsAdjustedPeak_KVARH);
					}

					query = "select NVL(sum(UNITSADJUSTED) ,0) from CP_CURRENTMETERINFO where SETNO = 2 AND METERTYPE = 3 AND CU_NAMECONTACTS_DETAIL_ID="
							+ header_id + "";
					System.out.println("Query  :" + query);
					rs1 = stm.executeQuery(query);
					System.out.println("Query executed :");

					if (rs1.next()) {
						unitsAdjustedPeak_MDI = rs1.getInt(1);
						System.out
								.println("@@@@@@@@@@@@\t unitsAdjustedPeak_MDI = "
										+ unitsAdjustedPeak_MDI);
					}
					// FOR NET METERING CASES

					query = "select NVL(sum(UNITSADJUSTED) ,0) from CP_CURRENTMETERINFO where SETNO = 3 AND METERTYPE = 1 AND CU_NAMECONTACTS_DETAIL_ID="
							+ header_id + "";
					System.out.println("Query  :" + query);
					ResultSet rs3 = stm.executeQuery(query);
					System.out.println("Query executed :");
					if (rs3.next()) {
						unitsAdjustedOffPeak_KWH_NM = rs3.getInt(1);
						System.out
								.println("@@@@@@@@@@@@ .. unitsAdjustedOffPeak_KWH_NM = "
										+ unitsAdjustedOffPeak_KWH_NM);
					}

					System.out.println(" Printed up to here  ,......    ");

					query = "select NVL(sum(UNITSADJUSTED) ,0) from CP_CURRENTMETERINFO where SETNO = 3 AND METERTYPE = 2 AND CU_NAMECONTACTS_DETAIL_ID="
							+ header_id + "";
					System.out.println("Query  :" + query);
					rs = stm.executeQuery(query);
					System.out.println("Query executed :");

					if (rs3.next()) {
						unitsAdjustedOffPeak_KVARH_NM = rs3.getInt(1);
						System.out
								.println("@@@@@@@@@@@@\tunitsAdjustedOffPeak_KVARH = "
										+ unitsAdjustedOffPeak_KVARH_NM);
					}

					query = "select NVL(sum(UNITSADJUSTED) ,0) from CP_CURRENTMETERINFO where SETNO = 3 AND METERTYPE = 3 AND CU_NAMECONTACTS_DETAIL_ID="
							+ header_id + "";
					System.out.println("Query  :" + query);
					rs = stm.executeQuery(query);
					System.out.println("Query executed :");

					if (rs3.next()) {
						unitsAdjustedOffPeak_MDI_NM = rs3.getInt(1);
						System.out
								.println("@@@@@@@@@@@@\tunitsAdjustedOffPeak_MDI = "
										+ unitsAdjustedOffPeak_MDI_NM);
					}

					query = "select NVL(sum(UNITSADJUSTED) ,0) from CP_CURRENTMETERINFO where SETNO = 4 AND METERTYPE = 1 AND CU_NAMECONTACTS_DETAIL_ID="
							+ header_id + "";
					System.out.println("Query  :" + query);
					ResultSet rs4 = stm.executeQuery(query);
					System.out.println("Query executed :");

					if (rs4.next()) {
						unitsAdjustedPeak_KWH_NM = rs4.getInt(1);
						System.out
								.println("@@@@@@@@@@@@\t unitsAdjustedPeak_KWH_NM = "
										+ unitsAdjustedPeak_KWH_NM);
					}

					query = "select NVL(sum(UNITSADJUSTED) ,0) from CP_CURRENTMETERINFO where SETNO = 4 AND METERTYPE = 2 AND CU_NAMECONTACTS_DETAIL_ID="
							+ header_id + "";
					System.out.println("Query  :" + query);
					rs4 = stm.executeQuery(query);
					System.out.println("Query executed :");

					if (rs4.next()) {
						unitsAdjustedPeak_KVARH_NM = rs4.getInt(1);
						System.out
								.println("@@@@@@@@@@@@ \t unitsAdjustedPeak_KVARH = "
										+ unitsAdjustedPeak_KVARH_NM);
					}

					query = "select NVL(sum(UNITSADJUSTED) ,0) from CP_CURRENTMETERINFO where SETNO = 4 AND METERTYPE = 3 AND CU_NAMECONTACTS_DETAIL_ID="
							+ header_id + "";
					System.out.println("Query  :" + query);
					rs4 = stm.executeQuery(query);
					System.out.println("Query executed :");

					if (rs4.next()) {
						unitsAdjustedPeak_MDI_NM = rs4.getInt(1);
						System.out
								.println("@@@@@@@@@@@@\t unitsAdjustedPeak_MDI 1 = "
										+ unitsAdjustedPeak_MDI_NM);
					}

					// NET METERING CASES END HERE ..

				}
				totalUnitsAdjusted = unitsAdjustedOffPeak_KWH
						+ unitsAdjustedPeak_KWH;
				totalUnitsAdjusted_nm = unitsAdjustedOffPeak_KWH_NM
						+ unitsAdjustedPeak_KWH_NM;
				// Query="update CP_TOTALUNITS set  UNITS_ADJUSTED_OFFPEAK_KWH = "+unitsAdjustedOffPeak_KWH+", UNITS_ADJUSTED_OFFPEAK_KVARH = "+unitsAdjustedOffPeak_KVARH+", UNITS_ADJUSTED_OFFPEAK_MDI = "+unitsAdjustedOffPeak_MDI+", UNITS_ADJUSTED_PEAK_KWH = "+unitsAdjustedPeak_KWH+", UNITS_ADJUSTED_PEAK_KVARH = "+unitsAdjustedPeak_KVARH+",UNITS_ADJUSTED_PEAK_MDI = "+unitsAdjustedPeak_MDI+", TOTAL_UNIT_ADJUSTED = "+totalUnitsAdjusted+" where CU_NAMECONTACTS_DETAIL_ID="+header_id+"";
				Query = "update CP_TOTALUNITS set  UNITS_ADJUSTED_OFFPEAK_KWH = "
						+ unitsAdjustedOffPeak_KWH
						+ ","
						+ " UNITS_ADJUSTED_OFFPEAK_KVARH = "
						+ unitsAdjustedOffPeak_KVARH
						+ ", "
						+ "UNITS_ADJUSTED_OFFPEAK_MDI = "
						+ unitsAdjustedOffPeak_MDI
						+ ","
						+ " UNITS_ADJUSTED_PEAK_KWH = "
						+ unitsAdjustedPeak_KWH
						+ ","
						+ " UNITS_ADJUSTED_PEAK_KVARH = "
						+ unitsAdjustedPeak_KVARH
						+ ","
						+ "UNITS_ADJUSTED_PEAK_MDI = "
						+ unitsAdjustedPeak_MDI
						+ ","
						+
						// Net metering
						"  UNITS_ADJUSTED_OFFPEAK_KWHNM = "
						+ unitsAdjustedOffPeak_KWH_NM
						+ ",\n"
						+ " UNITS_ADJUSTED_OFFPEAK_KVARHNM = "
						+ unitsAdjustedOffPeak_KVARH_NM
						+ ", \n"
						+ "UNITS_ADJUSTED_OFFPEAK_MDINM = "
						+ unitsAdjustedOffPeak_MDI_NM
						+ ",\n"
						+ " UNITS_ADJUSTED_PEAK_KWHNM = "
						+ unitsAdjustedPeak_KWH_NM
						+ ",\n"
						+ " UNITS_ADJUSTED_PEAK_KVARHNM = "
						+ unitsAdjustedPeak_KVARH_NM
						+ ",\n"
						+ "UNITS_ADJUSTED_PEAK_MDINM = "
						+ unitsAdjustedPeak_MDI_NM
						+ ",\n"
						+ " TOTAL_UNIT_ADJUSTEDNM = "
						+ totalUnitsAdjusted_nm
						+ ", \n"
						+

						// end net metering
						" TOTAL_UNIT_ADJUSTED = "
						+ totalUnitsAdjusted
						+ " "
						+ "where CU_NAMECONTACTS_DETAIL_ID=" + header_id + "";
				stm.executeUpdate(Query);

				// Query=" update CP_BUTTONS set SUBMIT  = 'N'  where CU_NAMECONTACTS_DETAIL_ID="+header_id+"";
				// stm.executeUpdate(Query);
				// GridTabUtil.refreshTab(p_grdTab_mTab, 7);
				System.out.println("query Testing Najib cta    ..... " + Query);

				// GridTabUtil.refreshTab(p_grdTab_mTab, 5);

			}

		} catch (Exception e) {
			e.printStackTrace();
			return "";
		}

		// GridTabUtil.refreshTab(p_grdTab_mTab, 5);
		GridTabUtil.refreshTab(p_grdTab_mTab, 6);
		// GridTabUtil.refreshTab(p_grdTab_mTab, 6);
		// // GridTabUtil.refreshTab(p_grdTab_mTab, 7);
		return "";
	}

	public String pbl_str_totalUnitsAdjusted_1(Properties p_ctx,
			int p_int_WindowNo, GridTab p_grdTab_mTab,
			GridField p_grdFld_mField, Object p_obj_value) {
		System.out.println("@{}{}{}{}{}}{} Total Units Adjusted call out :"
				+ p_obj_value);
		if (p_obj_value == null) {
			return "";

		}// end if
		try {
			// p_grdTab_mTab.dataSave();

			int header_id = Integer.parseInt(p_grdTab_mTab.getValue(
					"CU_NAMECONTACTS_DETAIL_ID").toString());
			System.out.println("header_id:  " + header_id);
			int tariff = 0;
			int Cust_ID = 0;
			int Conn_Type = 0;
			int TimeSlices = 0;
			String Query = "SELECT distinct trf_code,CUSTOMERID FROM CU_NAMECONTACTS_DETAIL inner join TBL_MD_TARIFFS on TARIFF = TRF_ABBREVIATION WHERE CU_NAMECONTACTS_DETAIL_ID = "
					+ header_id + "";
			System.out.println("Query  :" + Query);
			Statement stm = DB.createStatement();
			ResultSet rst = stm.executeQuery(Query);
			System.out.println("Query executed :");

			if (rst.next()) {
				tariff = rst.getInt(1);
				System.out.println("@@@@@@@@@@@@\t tariff = " + tariff);
				Cust_ID = rst.getInt(2);
				System.out.println("@@@@@@@@@@@@\t Cust_ID = " + Cust_ID);
			}
			String Query1 = "SELECT CUST_CONNECTIONTYPE FROM TBL_MD_CUSTOMERS WHERE CUST_ID = "
					+ Cust_ID + "";
			System.out.println("Query1  :" + Query1);
			ResultSet rslt1 = stm.executeQuery(Query1);
			if (rslt1.next()) {
				Conn_Type = rslt1.getInt(1);
				System.out.println("@@@@@@@@@@@@\t Conn_Type = " + Conn_Type);
			}
			String Query2 = "SELECT TRF_NOOFTIMESLICES FROM tbl_md_tariffs WHERE TRF_CODE = "
					+ tariff + "";
			System.out.println("Query1  :" + Query2);
			ResultSet rs2 = stm.executeQuery(Query2);
			if (rs2.next()) {
				TimeSlices = rs2.getInt(1);
				System.out.println("@@@@@@@@@@@@\t TimeSlices = " + TimeSlices);
			}
			// double
			// unitsCharged=Double.parseDouble(p_grdTab_mTab.getValue("CHANGEDMR").toString());
			// System.out.println("unitsCharged:  "+unitsCharged);

			double unitstobeCharged = Double.parseDouble(p_grdTab_mTab
					.getValue("TOBECHANGEDMR").toString());
			System.out.println("unitstobeCharged:  " + unitstobeCharged);

			double meterRange = Double.parseDouble(p_grdTab_mTab.getValue(
					"METERRANGE").toString());
			System.out.println("meterRange:  " + meterRange);

			double mf = Double.parseDouble(p_grdTab_mTab.getValue(
					"MULTIPLYFACTOR").toString());
			System.out.println("mf:  " + mf);

			int meterStatus = Integer.parseInt(p_grdTab_mTab.getValue(
					"METERSTATUS").toString());
			System.out.println("meterStatus:  " + meterStatus);

			double previousMR = Double.parseDouble(p_grdTab_mTab.getValue(
					"PREVIOUSMR").toString());
			System.out.println("previousMR:  " + previousMR);

			double previousCharged = Double.parseDouble(p_grdTab_mTab.getValue(
					"CHANGEDMR").toString());
			System.out.println("previousCharged:  " + previousCharged);

			double UnitsAdjusted = 0, result = 0;
			double UnitsAdjusted_previous = 0;
			double UnitsAdjusted_present = 0;

			if ((Conn_Type == 1 && meterStatus == 7)
					|| ((Conn_Type == 2 || Conn_Type == 3) && meterStatus == 5)) {
				result = 1;
				for (int i = 0; i < meterRange; i++) {
					result *= 10;
					// Rounding the value of Units Adjustment By AQ 7/2/2015
				}// end of for loop
				UnitsAdjusted_present = ((result - previousMR + unitstobeCharged) * mf);
				System.out.println("#############\t\tUnitsAdjusted_present:"
						+ UnitsAdjusted_present);
				UnitsAdjusted_previous = ((previousCharged - previousMR) * mf);
				System.out.println("#############\t\tUnitsAdjusted_previous:"
						+ UnitsAdjusted_previous);
				UnitsAdjusted = UnitsAdjusted_present - UnitsAdjusted_previous;
				System.out.println("#############\t\tUnitsAdjusted:"
						+ UnitsAdjusted);
				p_grdTab_mTab.setValue("UNITSADJUSTED",
						String.valueOf(Math.round(UnitsAdjusted))); // LESCO: UnsignedNumNew (10001689) is a text field in iDempiere; a Double failed the save
				System.out.println("Units Adjusted:" + UnitsAdjusted);

			}// end of if
				// Rounding the value of Units Adjustment By AQ 7/2/2015
			else {
				UnitsAdjusted_present = (unitstobeCharged - previousMR) * mf;
				System.out.println("#############\t\tUnitsAdjusted_present:"
						+ UnitsAdjusted_present);
				UnitsAdjusted_previous = (previousCharged - previousMR) * mf;
				System.out.println("#############\t\tUnitsAdjusted_previous:"
						+ UnitsAdjusted_previous);
				UnitsAdjusted = UnitsAdjusted_present - UnitsAdjusted_previous;
				System.out.println("#############\t\tUnitsAdjusted:"
						+ UnitsAdjusted);
				p_grdTab_mTab.setValue("UNITSADJUSTED",
						String.valueOf(Math.round(UnitsAdjusted))); // LESCO: UnsignedNumNew (10001689) is a text field in iDempiere; a Double failed the save
				System.out.println("units Adjusted: " + UnitsAdjusted);
			}// end else

			// p_grdTab_mTab.setValue("UNITSADJUSTED",(double)UnitsAdjusted);

			double totalUnitsAdjusted = 0;
			double unitsAdjustedOffPeak_KWH = 0;
			double unitsAdjustedOffPeak_KVARH = 0;
			double unitsAdjustedOffPeak_MDI = 0;
			double unitsAdjustedPeak_KWH = 0;
			double unitsAdjustedPeak_KVARH = 0;
			double unitsAdjustedPeak_MDI = 0;
			p_grdTab_mTab.dataSave(false);

			if (tariff == 53 || tariff == 47 || tariff == 48) {
				String query = "select sum(UNITSADJUSTED) from CP_CURRENTMETERINFO where SETNO != 1 AND METERTYPE = 1 AND CU_NAMECONTACTS_DETAIL_ID="
						+ header_id + "";
				System.out.println("Query  :" + query);
				ResultSet rs = stm.executeQuery(query);
				System.out.println("Query executed :");

				if (rs.next()) {
					unitsAdjustedOffPeak_KWH = rs.getInt(1);
					System.out
							.println("@@@@@@@@@@@@\tunitsAdjustedOffPeak_KWH = "
									+ unitsAdjustedOffPeak_KWH);
				}

				query = "select sum(UNITSADJUSTED) from CP_CURRENTMETERINFO where SETNO != 1 AND METERTYPE = 2 AND CU_NAMECONTACTS_DETAIL_ID="
						+ header_id + "";
				System.out.println("Query  :" + query);
				rs = stm.executeQuery(query);
				System.out.println("Query executed :");

				if (rs.next()) {
					unitsAdjustedOffPeak_KVARH = rs.getInt(1);
					System.out
							.println("@@@@@@@@@@@@\tunitsAdjustedOffPeak_KVARH = "
									+ unitsAdjustedOffPeak_KVARH);
				}

				query = "select sum(UNITSADJUSTED) from CP_CURRENTMETERINFO where SETNO != 1 AND METERTYPE = 3 AND CU_NAMECONTACTS_DETAIL_ID="
						+ header_id + "";
				System.out.println("Query  :" + query);
				rs = stm.executeQuery(query);
				System.out.println("Query executed :");

				if (rs.next()) {
					unitsAdjustedOffPeak_MDI = rs.getInt(1);
					System.out
							.println("@@@@@@@@@@@@\tunitsAdjustedOffPeak_MDI = "
									+ unitsAdjustedOffPeak_MDI);
				}

				query = "select sum(UNITSADJUSTED) from CP_CURRENTMETERINFO where SETNO = 1 AND METERTYPE = 1 AND CU_NAMECONTACTS_DETAIL_ID="
						+ header_id + "";
				System.out.println("Query  :" + query);
				ResultSet rs1 = stm.executeQuery(query);
				System.out.println("Query executed :");

				if (rs1.next()) {
					unitsAdjustedPeak_KWH = rs1.getInt(1);
					System.out
							.println("@@@@@@@@@@@@\t unitsAdjustedPeak_KWH = "
									+ unitsAdjustedPeak_KWH);
				}

				query = "select sum(UNITSADJUSTED) from CP_CURRENTMETERINFO where SETNO = 1 AND METERTYPE = 2 AND CU_NAMECONTACTS_DETAIL_ID="
						+ header_id + "";
				System.out.println("Query  :" + query);
				rs1 = stm.executeQuery(query);
				System.out.println("Query executed :");

				if (rs1.next()) {
					unitsAdjustedPeak_KVARH = rs1.getInt(1);
					System.out
							.println("@@@@@@@@@@@@\t unitsAdjustedPeak_KVARH = "
									+ unitsAdjustedPeak_KVARH);
				}

				query = "select sum(UNITSADJUSTED) from CP_CURRENTMETERINFO where SETNO = 1 AND METERTYPE = 3 AND CU_NAMECONTACTS_DETAIL_ID="
						+ header_id + "";
				System.out.println("Query  :" + query);
				rs1 = stm.executeQuery(query);
				System.out.println("Query executed :");

				if (rs1.next()) {
					unitsAdjustedPeak_MDI = rs1.getInt(1);
					System.out
							.println("@@@@@@@@@@@@\t unitsAdjustedPeak_MDI = "
									+ unitsAdjustedPeak_MDI);
				}
			} else if (TimeSlices == 1) {
				String query = "select sum(UNITSADJUSTED) from CP_CURRENTMETERINFO where METERTYPE = 1 AND CU_NAMECONTACTS_DETAIL_ID="
						+ header_id + "";
				System.out.println("Query  :" + query);
				ResultSet rs = stm.executeQuery(query);
				System.out.println("Query executed :");

				if (rs.next()) {
					unitsAdjustedOffPeak_KWH = rs.getInt(1);
					System.out
							.println("@@@@@@@@@@@@\tunitsAdjustedOffPeak_KWH = "
									+ unitsAdjustedOffPeak_KWH);
				}

				query = "select sum(UNITSADJUSTED) from CP_CURRENTMETERINFO where METERTYPE = 2 AND CU_NAMECONTACTS_DETAIL_ID="
						+ header_id + "";
				System.out.println("Query  :" + query);
				rs = stm.executeQuery(query);
				System.out.println("Query executed :");

				if (rs.next()) {
					unitsAdjustedOffPeak_KVARH = rs.getInt(1);
					System.out
							.println("@@@@@@@@@@@@\tunitsAdjustedOffPeak_KVARH = "
									+ unitsAdjustedOffPeak_KVARH);
				}

				query = "select sum(UNITSADJUSTED) from CP_CURRENTMETERINFO where METERTYPE = 3 AND CU_NAMECONTACTS_DETAIL_ID="
						+ header_id + "";
				System.out.println("Query  :" + query);
				rs = stm.executeQuery(query);
				System.out.println("Query executed :");

				if (rs.next()) {
					unitsAdjustedOffPeak_MDI = rs.getInt(1);
					System.out
							.println("@@@@@@@@@@@@\tunitsAdjustedOffPeak_MDI = "
									+ unitsAdjustedOffPeak_MDI);
				}
			} else {
				String query = "select sum(UNITSADJUSTED) from CP_CURRENTMETERINFO where SETNO != 2 AND METERTYPE = 1 AND CU_NAMECONTACTS_DETAIL_ID="
						+ header_id + "";
				System.out.println("Query  :" + query);
				ResultSet rs = stm.executeQuery(query);
				System.out.println("Query executed :");

				if (rs.next()) {
					unitsAdjustedOffPeak_KWH = rs.getInt(1);
					System.out
							.println("@@@@@@@@@@@@\tunitsAdjustedOffPeak_KWH = "
									+ unitsAdjustedOffPeak_KWH);
				}

				query = "select sum(UNITSADJUSTED) from CP_CURRENTMETERINFO where SETNO != 2 AND METERTYPE = 2 AND CU_NAMECONTACTS_DETAIL_ID="
						+ header_id + "";
				System.out.println("Query  :" + query);
				rs = stm.executeQuery(query);
				System.out.println("Query executed :");

				if (rs.next()) {
					unitsAdjustedOffPeak_KVARH = rs.getInt(1);
					System.out
							.println("@@@@@@@@@@@@\tunitsAdjustedOffPeak_KVARH = "
									+ unitsAdjustedOffPeak_KVARH);
				}

				query = "select sum(UNITSADJUSTED) from CP_CURRENTMETERINFO where SETNO != 2 AND METERTYPE = 3 AND CU_NAMECONTACTS_DETAIL_ID="
						+ header_id + "";
				System.out.println("Query  :" + query);
				rs = stm.executeQuery(query);
				System.out.println("Query executed :");

				if (rs.next()) {
					unitsAdjustedOffPeak_MDI = rs.getInt(1);
					System.out
							.println("@@@@@@@@@@@@\tunitsAdjustedOffPeak_MDI = "
									+ unitsAdjustedOffPeak_MDI);
				}

				query = "select sum(UNITSADJUSTED) from CP_CURRENTMETERINFO where SETNO = 2 AND METERTYPE = 1 AND CU_NAMECONTACTS_DETAIL_ID="
						+ header_id + "";
				System.out.println("Query  :" + query);
				ResultSet rs1 = stm.executeQuery(query);
				System.out.println("Query executed :");

				if (rs1.next()) {
					unitsAdjustedPeak_KWH = rs1.getInt(1);
					System.out
							.println("@@@@@@@@@@@@\t unitsAdjustedPeak_KWH = "
									+ unitsAdjustedPeak_KWH);
				}

				query = "select sum(UNITSADJUSTED) from CP_CURRENTMETERINFO where SETNO = 2 AND METERTYPE = 2 AND CU_NAMECONTACTS_DETAIL_ID="
						+ header_id + "";
				System.out.println("Query  :" + query);
				rs1 = stm.executeQuery(query);
				System.out.println("Query executed :");

				if (rs1.next()) {
					unitsAdjustedPeak_KVARH = rs1.getInt(1);
					System.out
							.println("@@@@@@@@@@@@\t unitsAdjustedPeak_KVARH = "
									+ unitsAdjustedPeak_KVARH);
				}

				query = "select sum(UNITSADJUSTED) from CP_CURRENTMETERINFO where SETNO = 2 AND METERTYPE = 3 AND CU_NAMECONTACTS_DETAIL_ID="
						+ header_id + "";
				System.out.println("Query  :" + query);
				rs1 = stm.executeQuery(query);
				System.out.println("Query executed :");

				if (rs1.next()) {
					unitsAdjustedPeak_MDI = rs1.getInt(1);
					System.out
							.println("@@@@@@@@@@@@\t unitsAdjustedPeak_MDI = "
									+ unitsAdjustedPeak_MDI);
				}
			}
			totalUnitsAdjusted = unitsAdjustedOffPeak_KWH
					+ unitsAdjustedOffPeak_KVARH + unitsAdjustedOffPeak_MDI
					+ unitsAdjustedPeak_KWH + unitsAdjustedPeak_KVARH
					+ unitsAdjustedPeak_MDI;

			Query = "update CP_TOTALUNITS set  UNITS_ADJUSTED_OFFPEAK_KWH = "
					+ unitsAdjustedOffPeak_KWH
					+ ", UNITS_ADJUSTED_OFFPEAK_KVARH = "
					+ unitsAdjustedOffPeak_KVARH
					+ ", UNITS_ADJUSTED_OFFPEAK_MDI = "
					+ unitsAdjustedOffPeak_MDI + ", UNITS_ADJUSTED_PEAK_KWH = "
					+ unitsAdjustedPeak_KWH + ", UNITS_ADJUSTED_PEAK_KVARH = "
					+ unitsAdjustedPeak_KVARH + ",UNITS_ADJUSTED_PEAK_MDI = "
					+ unitsAdjustedPeak_MDI + ", TOTAL_UNIT_ADJUSTED = "
					+ totalUnitsAdjusted + " where CU_NAMECONTACTS_DETAIL_ID="
					+ header_id + "";
			stm.executeUpdate(Query);

			Query = "update CP_BUTTONS set SUBMIT  = 'N'  where CU_NAMECONTACTS_DETAIL_ID="
					+ header_id + "";
			stm.executeUpdate(Query);
			GridTabUtil.refreshTab(p_grdTab_mTab, 7);
			System.out.println("query Testing Najib 3..... " + Query);

			// GridTabUtil.refreshTab(p_grdTab_mTab, 5);
		} catch (Exception e) {
			e.printStackTrace();
			return "";
		}
		GridTabUtil.refreshTab(p_grdTab_mTab, 6);
		// GridTabUtil.refreshTab(p_grdTab_mTab, 7);
		return "";
	}

	// ################################################################################//
	// ///////////**************** Total Units Charged Callout
	// ****************/////////////
	// ###############################################################################//

	public String pbl_str_totalUnitsCharged(Properties p_ctx,
			int p_int_WindowNo, GridTab p_grdTab_mTab,
			GridField p_grdFld_mField, Object p_obj_value) {
		System.out.println("@{}{}{}{}{}}{} Total Units Charged call out :"
				+ p_obj_value);
		if (p_obj_value == null) {
			return "";

		}// end if
		try {
			int header_id = Integer.parseInt(p_grdTab_mTab.getValue(
					"CU_NAMECONTACTS_DETAIL_ID").toString());
			System.out.println("header_id:  " + header_id);
			int Cust_ID = 0;
			Statement stm = DB.createStatement();
			String query = "select CUSTOMERID from CU_NAMECONTACTS_DETAIL where CU_NAMECONTACTS_DETAIL_ID="
					+ header_id + "";

			System.out.println("Query  :" + query);
			ResultSet rst = stm.executeQuery(query);
			System.out.println("Query executed :");

			if (rst.next()) {
				// if (rs.getInt(1)!=0)
				// {
				Cust_ID = rst.getInt(1);
				System.out.println("@@@@@@@@@@@@\tCust_ID = " + Cust_ID);
				// }
			}

			p_grdTab_mTab.dataSave(false);

			double int_No_of_Months = Double.parseDouble(p_grdTab_mTab
					.getValue("NOOFMONTHS").toString());
			System.out.println("int_No_of_Months:  " + int_No_of_Months);

			if (int_No_of_Months > 13 || int_No_of_Months <= 0) {
				p_grdTab_mTab.fireDataStatusEEvent("Error", "No of Months must be between 1-13", true);
				p_grdTab_mTab.setValue("UNITS_CHARGED", null);
				return "";
			}

			double totalUnitsCharged = 0;

			p_grdTab_mTab.dataSave(false);
			query = "SELECT sum(UMRD_UNITSTOBEBILLED) FROM TBL_MRDETAIL "
					+ " inner join tbl_doc_index on TBL_MRDETAIL.UMRD_DOC_ID_REF = tbl_doc_index.DOC_ID"
					+ " WHERE UMRD_CUST_ID_REF = "
					+ Cust_ID
					+ " "
					+ " AND DOC_BILLCYC_ID_REF between (select BILLCYC_ID FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1) - ("
					+ int_No_of_Months
					+ " - 1) AND (select BILLCYC_ID FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1) ";

			System.out.println("Query  :" + query);
			ResultSet rs = stm.executeQuery(query);
			System.out.println("Query executed :");

			if (rs.next()) {
				// if (rs.getInt(1)!=0)
				// {
				totalUnitsCharged = rs.getInt(1);
				System.out.println("@@@@@@@@@@@@\totalUnitsCharged = "
						+ totalUnitsCharged);
				// }
			}

			// p_grdTab_mTab.dataSave(false);

			p_grdTab_mTab.setValue("UNITS_CHARGED", (double) totalUnitsCharged);
			System.out.println("total Units Charged:" + totalUnitsCharged);

		} catch (Exception e) {
			e.printStackTrace();
			return "";
		}
		GridTabUtil.refreshTab(p_grdTab_mTab, 6);
		return "";
	}// end of method

	// ---------------------------
	public String pbl_str_ReadOnly(Properties p_ctx, int p_int_WindowNo,
			GridTab p_grdTab_mTab, GridField p_grdFld_mField, Object p_obj_value) {
		System.out.println("@{}{}{}{}{}}{} Read only Call out :" + p_obj_value);
		if (p_obj_value == null) {
			return "";

		}// end if
		try {
			int header_id = Integer.parseInt(p_grdTab_mTab.getValue(
					"CU_NAMECONTACTS_DETAIL_ID").toString());
			System.out.println("header_id:  " + header_id);
			Statement stm = DB.createStatement();

			/*
			 * String Query =
			 * "update cp_category set ELECTRICITY_DUTY_ADJ = 0, ADV_IT = 0 , REBATE = 0 ,FCSUR =0 ,AGR_TARIFF_SUBSIDY = 0 , AGR_FIXCHARGE_SUBSIDY = 0 , AGR_GST_SUBSIDY =0 , ADDITIONAL_SALES_TAX = 0 , ZRIR_VAR =0 ,ZRIR_FIX =0 , ZRIR_FC =0 , ZRIR_NJS= 0 ,ZRIR_SEASIONAL =0 , ISP_2019 =0 , INETR_DISCO_TRF_R =0 , ADJ_NOTE_NO = null , ADJ_DATE = null , DET_CATEGORY = null ,"
			 * +
			 * "GST_ADJ = 0, GSTSUBSIDY_ADJ = 0, NJSURCHARGE_ADJ = 0, VARIABLE_CHARGES_ADJ = 0,TOTAL_ADJUSTMENT = 0 , EMPTY = 0 ,"
			 * +
			 * "WHITAX_ADJ = 0, SALESTAX_ADJ = 0, SEASONAL_CHARGES_ADJ = 0,EQ_SURCHARGE = 0, METER_RENT_ADJ = 0, SERVICE_RENT_ADJ = 0 ,FIXED_CHARGES_ADJ = 0,LPFPANELTY_ADJ =0, LPSURCHARGE_ADJ =0 where CU_NAMECONTACTS_DETAIL_ID = "
			 * +header_id+" ";
			 */
			
			
			String Query = "update cp_category set "
					+ " WDI25_VAR = 0 ,WDI25_FCSUR = 0 , WDI25_AQTA =0 , SALESTAX = 0,  ADJ_NOTE_NO = NULL , ADJ_DATE = NULL , GST = 0,ELECTRICITY_DUTY = 0,NJSURCHARGE = 0,METER_RENT = 0, "
					+ " GSTSUBSIDY = 0,SERVICE_RENT = 0,VARIABLE_CHARGES = 0,FIXED_CHARGES = 0,LPFPANELTY = 0, "
					+ " SEASONAL_CHARGES = 0,WHITAX = 0,LPSURCHARGE = 0,SALESTAX_TB = 0,GST_TB = 0,ELECTRICITY_DUTY_TB = 0, "
					+ " NJSURCHARGE_TB = 0,METER_RENT_TB = 0,GSTSUBSIDY_TB = 0,SERVICE_RENT_TB = 0,VARIABLE_CHARGES_TB = 0, "
					+ " FIXED_CHARGES_TB = 0,LPFPANELTY_TB = 0,SEASONAL_CHARGES_TB = 0,WHITAX_TB = 0,LPSURCHARGE_TB = 0, "
					+ " SALESTAX_ADJ = 0,GST_ADJ = 0,ELECTRICITY_DUTY_ADJ = 0,NJSURCHARGE_ADJ = 0,METER_RENT_ADJ = 0,GSTSUBSIDY_ADJ = 0, "
					+ " SERVICE_RENT_ADJ = 0,VARIABLE_CHARGES_ADJ = 0,FIXED_CHARGES_ADJ = 0,LPFPANELTY_ADJ = 0,SEASONAL_CHARGES_ADJ = 0, "
					+ " WHITAX_ADJ = 0,LPSURCHARGE_ADJ = 0,TOTAL_ADJUSTMENT = 0,VARIABLE_TB = 0,FIXED_TB = 0,VARIABLE_ADJ = 0,FIXED_ADJ = 0, "
					+ " EMPTY = 0,VARIABLE = 0,FIXED = 0,EQ_SURCHARGE = 0,EITTAX_ADJ = 0,F_TAX = 0,ADV_IT = 0,ST_RETAILER = 0,IT_STEALMELTERS = 0, "
					+ " DSSUR = 0,UOFSUR = 0,FCSUR = 0,TRSUR = 0,AGR_TARIFF_SUBSIDY = 0,AGR_FIXCHARGE_SUBSIDY = 0,AGR_GST_SUBSIDY = 0, "
					+ " REBATE = 0,ADDITIONAL_SALES_TAX = 0,ZRIR_VAR = 0,ZRIR_FIX = 0,ZRIR_FC = 0,ZRIR_NJS = 0,ZRIR_SEASIONAL = 0," +
					"ISP_2019 = 0,INETR_DISCO_TRF_R = 0 , AQTA = 0 ,AQTA2 = 0 ,ADMC = 0 ,AQTA3 = 0 ,AQTA4 = 0 ,AQTA5 = 0 , AQTA7 = 0 , ZRIR_AQTA1  = 0" +
					"  , ZRIR_AQTA2  = 0, ZRIR_AQTA3  = 0,ZRIR_AQTA4  = 0,ZRIR_AQTA5  = 0,ZRIR_AQTA7  = 0,ISP2_TARIFF_DIFF = 0 ,ISP2_RELIEF = 0 ," +
					"ISP2_DISCOUNT = 0 ,ISP2_AQTA3 = 0 ,ISP2_AQTA4  = 0 ,ISP2_AQTA5  = 0 ,ISP2_AQTA7  = 0 , ZRIR_ADMC  = 0 , UMPL_AQTA = 0 , UMPL_AQTA7 = 0 , UMPL_VAR = 0  , PMREL22 = 0 ," 
					    +"   FPA_ETAX = 0 "  
					    +" , FPA_GST =  0"
					    +" , FPA_VC = 0"
					    +" , FPA_ED =  0 "
//					    +" , FPA_EQSUR = 0"
					    +" , FPA_FTAX = 0"
					    +" , FPA_STR = 0"
//					    +" , FPA_PAGS = 0"
					    +" , FPA_IT = 0"
					    +" , FPA_AITAX = 0"
//					    +" , FPA_ZRIR_VAR = 0"
					    +" , FPA_TOTAL = 0 , FPA_BILL_ADJ_TOTAL = 0"
					+ " where CU_NAMECONTACTS_DETAIL_ID = " + header_id + " ";
			stm.executeUpdate(Query);
			// ResultSet rst_RS =
			// pbl_cls_DBChecks.pbl_stc_rst_executeQuery(Query);
			System.out.println("@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@  Query====="
					+ Query);
			GridTabUtil.refreshTab(p_grdTab_mTab, 3);

			String query1 = "update CP_CURRENTMETERINFO set TOBECHANGEDMR = NULL , UNITSADJUSTED = NULL "
					+ "where CU_NAMECONTACTS_DETAIL_ID=" + header_id + "";
			stm.executeUpdate(query1);
			System.out
					.println("@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@ Query1  MR   === "
							+ query1);
			GridTabUtil.refreshTab(p_grdTab_mTab, 5);

			// String
			// query="update CP_TOTALUNITS set TOTAL_UNIT_ADJUSTED=0,UNITS_CHARGED=0,  UNITS_ADJUSTED_OFFPEAK_KWH = 0,  UNITS_ADJUSTED_PEAK_KWH = 0,  UNITS_CHARGED_OFFPEAK_KWH = 0,  UNITS_CHARGED_PEAK_KWH = 0,  UNITS_ADJUSTED_OFFPEAK_KVARH = 0,  UNITS_ADJUSTED_OFFPEAK_MDI = 0,  UNITS_ADJUSTED_PEAK_KVARH = 0,  UNITS_ADJUSTED_PEAK_MDI = 0,  UNITS_CHARGED_OFFPEAK_KVARH = 0,  UNITS_CHARGED_OFFPEAK_MDI = 0,  UNITS_CHARGED_PEAK_KVARH = 0,  UNITS_CHARGED_PEAK_MDI = 0 ,NOOFMONTHS = 0, BILLING_MONTH = null,CALCULATE_ADJUSTMENTS = 'Y' where CU_NAMECONTACTS_DETAIL_ID="+header_id+"";
			// stm.executeUpdate(query);
			// System.out.println("@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@ Query==="+query);
			// GridTabUtil.refreshTab(p_grdTab_mTab, 6);
			//
			String query = "update CP_TOTALUNITS set TOTAL_UNIT_ADJUSTED=0,UNITS_CHARGED=0,  UNITS_ADJUSTED_OFFPEAK_KWH = 0, \n"
					+ " UNITS_ADJUSTED_PEAK_KWH = 0,  UNITS_CHARGED_OFFPEAK_KWH = 0,  UNITS_CHARGED_PEAK_KWH = 0, \n"
					+ " UNITS_ADJUSTED_OFFPEAK_KVARH = 0,  UNITS_ADJUSTED_OFFPEAK_MDI = 0,  UNITS_ADJUSTED_PEAK_KVARH = 0, \n"
					+ " UNITS_ADJUSTED_PEAK_MDI = 0,  UNITS_CHARGED_OFFPEAK_KVARH = 0,  UNITS_CHARGED_OFFPEAK_MDI = 0, \n "
					+ " UNITS_CHARGED_PEAK_KVARH = 0,  UNITS_CHARGED_PEAK_MDI = 0 ,NOOFMONTHS = 0,\n "
					+ " TOTAL_UNIT_ADJUSTEDNM  = 0 , \n"
					+ " UNITS_CHARGEDNM  = 0 , UNITS_ADJUSTED_OFFPEAK_KWHNM  = 0 ,UNITS_ADJUSTED_PEAK_KWHNM  = 0 ,"
					+ " UNITS_CHARGED_OFFPEAK_KWHNM = 0 , "
					+ " UNITS_CHARGED_PEAK_KWHNM = 0 ,  UNITS_ADJUSTED_OFFPEAK_KVARHNM = 0 ,\n"
					+ " UNITS_ADJUSTED_OFFPEAK_MDINM = 0 ,UNITS_ADJUSTED_PEAK_KVARHNM = 0 ,  UNITS_ADJUSTED_PEAK_MDINM = 0 ,\n "
					+ " UNITS_CHARGED_OFFPEAK_KVARHNM = 0 ,  UNITS_CHARGED_OFFPEAK_MDINM = 0 , \n"
					+ " UNITS_CHARGED_PEAK_KVARHNM = 0 ,UNITS_CHARGED_PEAK_MDINM = 0 , \n "
					+ " BILLING_MONTH = null,CALCULATE_ADJUSTMENTS = 'Y' where CU_NAMECONTACTS_DETAIL_ID="
					+ header_id + "";
			stm.executeUpdate(query);
			System.out.println("@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@ Query==="
					+ query);
			GridTabUtil.refreshTab(p_grdTab_mTab, 6);

			query = "update CP_WAPDAEMPLOYEE set VAIABLE_CHARGES=0,GST=0,  NJS = 0,  TOTAL_AMOUNT = 0,  UNITS_ADJUSTED = 0 where CU_NAMECONTACTS_DETAIL_ID="
					+ header_id + "";
			stm.executeUpdate(query);
			System.out.println("@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@ Query==="
					+ query);
			GridTabUtil.refreshTab(p_grdTab_mTab, 4);

			// p_grdTab_mTab.setValue("CALCULATE_ADJUSTMENTS",'Y');

		} catch (Exception e) {
			e.printStackTrace();
			return "";
		}
		GridTabUtil.refreshTab(p_grdTab_mTab, 3);
		GridTabUtil.refreshTab(p_grdTab_mTab, 6);
		return "";
	}// end of method

	// ################################################################################//
	// ///////////**************** Subsidies Units Adjusted Callout
	// ****************/////////////
	// ###############################################################################//

	public String pbl_str_subsidiesUnitsAdjusted(Properties p_ctx,
			int p_int_WindowNo, GridTab p_grdTab_mTab,
			GridField p_grdFld_mField, Object p_obj_value) {
		System.out.println("@{}{}{}{}{}}{} Total Units Adjusted call out :"
				+ p_obj_value);
		// if (p_obj_value==null)
		// {
		// return "";
		//
		// }//end if
		try {
			// String colName = p_grdFld_mField.getColumnName();
			// System.out.println("@@@@@@@@@@@@@@@\t\tcolName ="+colName);
			// //p_grdTab_mTab.dataSave(false);
			//
			// String column=colName.substring(0,colName.lastIndexOf("_"));
			// System.out.println("@@@@@@@@@@@@@@@\t\tcolumn ="+column);
			//
			// String col_value = p_grdTab_mTab.getValue(column).toString();
			// System.out.println("@@@@@@@@@@@@@@@\t\tcol_value ="+col_value);
			// p_grdTab_mTab.dataSave(false);

			// p_grdTab_mTab.setValue(column+"_Adj",(double)(Double.parseDouble(p_grdTab_mTab.getValue(column).toString())-Double.parseDouble(p_obj_value.toString())));

			// double adjestedvalue =
			// Double.parseDouble(p_obj_value.toString());

			// double
			// total_adj=Double.parseDouble(p_obj_value.toString())-Double.parseDouble(p_grdTab_mTab.getValue(col_name+"_Tb").toString());
			// p_grdTab_mTab.dataSave(false);
			double total_adj = 0;
			double federal = 0;
			double federal_other = 0;
			double federal_njs = 0;
			double provincial = 0;
			double provincial_others = 0;
			double provincial_njs = 0;
			double localBodies = 0;
			double localBodies_others = 0;
			double localBodies_njs = 0;
			double wapda = 0;
			double wapda_others = 0;
			double wapda_njs = 0;

			if (p_grdTab_mTab.getValue("FEDERAL_ADJ") != null) {
				federal = Double.parseDouble(p_grdTab_mTab.getValue(
						"FEDERAL_ADJ").toString());
			} else {
				federal = 0;
			}
			if (p_grdTab_mTab.getValue("FEDERAL_OTHERS_ADJ") != null) {
				federal_other = Double.parseDouble(p_grdTab_mTab.getValue(
						"FEDERAL_OTHERS_ADJ").toString());
			} else {
				federal_other = 0;
			}
			if (p_grdTab_mTab.getValue("FEDERAL_NJS_ADJ") != null) {
				federal_njs = Double.parseDouble(p_grdTab_mTab.getValue(
						"FEDERAL_NJS_ADJ").toString());
			} else {
				federal_njs = 0;
			}
			if (p_grdTab_mTab.getValue("PROVINCIAL_ADJ") != null) {
				provincial = Double.parseDouble(p_grdTab_mTab.getValue(
						"PROVINCIAL_ADJ").toString());
			} else {
				provincial = 0;
			}
			if (p_grdTab_mTab.getValue("PROVINCIAL_OTHERS_ADJ") != null) {
				provincial_others = Double.parseDouble(p_grdTab_mTab.getValue(
						"PROVINCIAL_OTHERS_ADJ").toString());
			} else {
				provincial_others = 0;
			}
			if (p_grdTab_mTab.getValue("PROVINCIAL_NJS_ADJ") != null) {
				provincial_njs = Double.parseDouble(p_grdTab_mTab.getValue(
						"PROVINCIAL_NJS_ADJ").toString());
			} else {
				provincial_njs = 0;
			}
			if (p_grdTab_mTab.getValue("LOCAL_BODIES_ADJ") != null) {
				localBodies = Double.parseDouble(p_grdTab_mTab.getValue(
						"LOCAL_BODIES_ADJ").toString());
			} else {
				localBodies = 0;
			}
			if (p_grdTab_mTab.getValue("LOCAL_BODIES_OTHERS_ADJ") != null) {
				localBodies_others = Double.parseDouble(p_grdTab_mTab.getValue(
						"LOCAL_BODIES_OTHERS_ADJ").toString());
			} else {
				localBodies_others = 0;
			}
			if (p_grdTab_mTab.getValue("LOCAL_BODIES_NJS_ADJ") != null) {
				localBodies_njs = Double.parseDouble(p_grdTab_mTab.getValue(
						"LOCAL_BODIES_NJS_ADJ").toString());
			} else {
				localBodies_njs = 0;
			}
			if (p_grdTab_mTab.getValue("WAPADA_ADJ") != null) {
				wapda = Double.parseDouble(p_grdTab_mTab.getValue("WAPADA_ADJ")
						.toString());
			} else {
				wapda = 0;
			}
			if (p_grdTab_mTab.getValue("WAPADA_OTHERS_ADJ") != null) {
				wapda_others = Double.parseDouble(p_grdTab_mTab.getValue(
						"WAPADA_OTHERS_ADJ").toString());
			} else {
				wapda_others = 0;
			}
			if (p_grdTab_mTab.getValue("WAPADA_NJS_ADJ") != null) {
				wapda_njs = Double.parseDouble(p_grdTab_mTab.getValue(
						"WAPADA_NJS_ADJ").toString());
			} else {
				wapda_njs = 0;
			}

			total_adj = federal + federal_other + federal_njs + provincial
					+ provincial_others + provincial_njs + localBodies
					+ localBodies_others + localBodies_njs + wapda
					+ wapda_others + wapda_njs;
			p_grdTab_mTab.setValue("TOTAL_ADJUSTMENTS", (double) total_adj);

			// p_grdTab_mTab.setValue("TOTAL_ADJUSTMENTS",p_grdTab_mTab.getValue("TOTAL_ADJUSTMENTS")==null?0:Double.parseDouble(p_grdTab_mTab.getValue("TOTAL_ADJUSTMENTS").toString())+((double)adjestedvalue));

		} catch (Exception e) {
			e.printStackTrace();
			return "";
		}
		// GridTabUtil.refreshTab(p_grdTab_mTab, 6);
		return "";
	}// end of method

	// ################################################################################//
	// ///////////**************** Subsidies Units Adjusted Callout
	// ****************/////////////
	// ###############################################################################//

	public String pbl_str_SetTotalUnits(Properties p_ctx, int p_int_WindowNo,
			GridTab p_grdTab_mTab, GridField p_grdFld_mField, Object p_obj_value) {
		System.out.println("@{}{}{}{}{}}{} Set Total Units call out :"
				+ p_obj_value);

		try {
			double adjustedOffPeak_KWH = 0;
			double adjustedOffPeak_KVARH = 0;
			double adjustedOffPeak_MDI = 0;
			double adjustedPeak_KWH = 0;
			double adjustedPeak_KVARH = 0;
			double adjustedPeak_MDI = 0;
			double chargedOffPeak_KWH = 0;
			double chargedOffPeak_KVARH = 0;
			double chargedOffPeak_MDI = 0;
			double chargedPeak_KWH = 0;
			double chargedPeak_KVARH = 0;
			double chargedPeak_MDI = 0;
			double totalAdjusted = 0;
			double totalCharged = 0;

			if (p_grdTab_mTab.getValue("UNITS_ADJUSTED_OFFPEAK_KWH") != null) {
				adjustedOffPeak_KWH = Double.parseDouble(p_grdTab_mTab
						.getValue("UNITS_ADJUSTED_OFFPEAK_KWH").toString());
			} else {
				adjustedOffPeak_KWH = 0;
			}
			if (p_grdTab_mTab.getValue("UNITS_ADJUSTED_OFFPEAK_KVARH") != null) {
				adjustedOffPeak_KVARH = Double.parseDouble(p_grdTab_mTab
						.getValue("UNITS_ADJUSTED_OFFPEAK_KVARH").toString());
			} else {
				adjustedOffPeak_KVARH = 0;
			}
			if (p_grdTab_mTab.getValue("UNITS_ADJUSTED_OFFPEAK_MDI") != null) {
				adjustedOffPeak_MDI = Double.parseDouble(p_grdTab_mTab
						.getValue("UNITS_ADJUSTED_OFFPEAK_MDI").toString());
			} else {
				adjustedOffPeak_MDI = 0;
			}
			if (p_grdTab_mTab.getValue("UNITS_ADJUSTED_PEAK_KWH") != null) {
				adjustedPeak_KWH = Double.parseDouble(p_grdTab_mTab.getValue(
						"UNITS_ADJUSTED_PEAK_KWH").toString());
			} else {
				adjustedPeak_KWH = 0;
			}
			if (p_grdTab_mTab.getValue("UNITS_ADJUSTED_PEAK_KVARH") != null) {
				adjustedPeak_KVARH = Double.parseDouble(p_grdTab_mTab.getValue(
						"UNITS_ADJUSTED_PEAK_KVARH").toString());
			} else {
				adjustedPeak_KVARH = 0;
			}
			if (p_grdTab_mTab.getValue("UNITS_ADJUSTED_PEAK_MDI") != null) {
				adjustedPeak_MDI = Double.parseDouble(p_grdTab_mTab.getValue(
						"UNITS_ADJUSTED_PEAK_MDI").toString());
			} else {
				adjustedPeak_MDI = 0;
			}
			if (p_grdTab_mTab.getValue("UNITS_CHARGED_OFFPEAK_KWH") != null) {
				chargedOffPeak_KWH = Double.parseDouble(p_grdTab_mTab.getValue(
						"UNITS_CHARGED_OFFPEAK_KWH").toString());
			} else {
				chargedOffPeak_KWH = 0;
			}
			if (p_grdTab_mTab.getValue("UNITS_CHARGED_OFFPEAK_KVARH") != null) {
				chargedOffPeak_KVARH = Double.parseDouble(p_grdTab_mTab
						.getValue("UNITS_CHARGED_OFFPEAK_KVARH").toString());
			} else {
				chargedOffPeak_KVARH = 0;
			}
			if (p_grdTab_mTab.getValue("UNITS_CHARGED_OFFPEAK_MDI") != null) {
				chargedOffPeak_MDI = Double.parseDouble(p_grdTab_mTab.getValue(
						"UNITS_CHARGED_OFFPEAK_MDI").toString());
			} else {
				chargedOffPeak_MDI = 0;
			}
			if (p_grdTab_mTab.getValue("UNITS_CHARGED_PEAK_KWH") != null) {
				chargedPeak_KWH = Double.parseDouble(p_grdTab_mTab.getValue(
						"UNITS_CHARGED_PEAK_KWH").toString());
			} else {
				chargedPeak_KWH = 0;
			}
			if (p_grdTab_mTab.getValue("UNITS_CHARGED_PEAK_KVARH") != null) {
				chargedPeak_KVARH = Double.parseDouble(p_grdTab_mTab.getValue(
						"UNITS_CHARGED_PEAK_KVARH").toString());
			} else {
				chargedPeak_KVARH = 0;
			}
			if (p_grdTab_mTab.getValue("UNITS_CHARGED_PEAK_MDI") != null) {
				chargedPeak_MDI = Double.parseDouble(p_grdTab_mTab.getValue(
						"UNITS_CHARGED_PEAK_MDI").toString());
			} else {
				chargedPeak_MDI = 0;
			}

			// totalAdjusted = adjustedOffPeak_KWH + adjustedOffPeak_KVARH +
			// adjustedOffPeak_MDI + adjustedPeak_KWH + adjustedPeak_KVARH +
			// adjustedPeak_MDI;
			totalAdjusted = adjustedOffPeak_KWH + adjustedPeak_KWH;
			// totalCharged = chargedOffPeak_KWH + chargedOffPeak_KVARH +
			// chargedOffPeak_MDI + chargedPeak_KWH + chargedPeak_KVARH +
			// chargedPeak_MDI;
			totalCharged = chargedOffPeak_KWH + chargedPeak_KWH;
			p_grdTab_mTab.setValue("TOTAL_UNIT_ADJUSTED",
					(double) totalAdjusted);
			p_grdTab_mTab.setValue("UNITS_CHARGED", (double) totalCharged);

			// p_grdTab_mTab.setValue("TOTAL_ADJUSTMENTS",p_grdTab_mTab.getValue("TOTAL_ADJUSTMENTS")==null?0:Double.parseDouble(p_grdTab_mTab.getValue("TOTAL_ADJUSTMENTS").toString())+((double)adjestedvalue));

		} catch (Exception e) {
			e.printStackTrace();
			return "";
		}

		// GridTabUtil.refreshTab(p_grdTab_mTab, 6);
		return "";
	}// end of method

	public String pbl_str_SetTotalUnits_with_netmetering(Properties p_ctx,
			int p_int_WindowNo, GridTab p_grdTab_mTab,
			GridField p_grdFld_mField, Object p_obj_value) {
		System.out.println("@{}{}{}{}{}}{} Set Total Units call out :"
				+ p_obj_value);
		System.out
				.println("@{}{}{}{}{}}{}  pbl_str_SetTotalUnits_with_netmetering  :");

		try {
			double adjustedOffPeak_KWH = 0;
			double adjustedOffPeak_KVARH = 0;
			double adjustedOffPeak_MDI = 0;
			double adjustedPeak_KWH = 0;
			double adjustedPeak_KVARH = 0;
			double adjustedPeak_MDI = 0;
			double chargedOffPeak_KWH = 0;
			double chargedOffPeak_KVARH = 0;
			double chargedOffPeak_MDI = 0;
			double chargedPeak_KWH = 0;
			double chargedPeak_KVARH = 0;
			double chargedPeak_MDI = 0;
			double totalAdjusted = 0;
			double totalCharged = 0;

			// ----------- for net metering

			double adjustedOffPeak_KWH_NM = 0;
			double adjustedOffPeak_KVARH_NM = 0;
			double adjustedOffPeak_MDI_NM = 0;
			double adjustedPeak_KWH_NM = 0;
			double adjustedPeak_KVARH_NM = 0;
			double adjustedPeak_MDI_NM = 0;
			double totalAdjusted_NM = 0;

			int int_cta_id_Ref = 0  ;
//			String str_cta_id_Ref = "";

			// if (p_grdTab_mTab.getValue("IS_CTA_ID_REF")!=null)
			// {
			// int_cta_id_Ref=Integer.parseInt(p_grdTab_mTab.getValue("IS_CTA_ID_REF").toString());
			// System.out.println(
			// " in call out int_cta_id_Ref is "+int_cta_id_Ref) ;
			// }
			// else
			// {
			// int_cta_id_Ref = 0;
			// }
//             int abc = Integer.parseInt(p_grdTab_mTab.getValue("IS_CTA_ID_REF").toString());
//			System.out.println(" cta value for testing ...... "+abc) ;
			
			if (p_grdTab_mTab.getValue("IS_CTA_ID_REF") != null) {
//				str_cta_id_Ref = p_grdTab_mTab.getValue("IS_CTA_ID_REF")
//						.toString();
				int_cta_id_Ref = Integer.parseInt(p_grdTab_mTab.getValue("IS_CTA_ID_REF").toString());
				
				System.out.println(" in  call out int_cta_id_Ref is "
						+ int_cta_id_Ref);
			}
			else {
				int_cta_id_Ref = 0;
			}

			if (int_cta_id_Ref == 0) {

				System.out.println(" cta with 0 is " + int_cta_id_Ref);

				if (p_grdTab_mTab.getValue("UNITS_ADJUSTED_OFFPEAK_KWH") != null) {
					adjustedOffPeak_KWH = Double.parseDouble(p_grdTab_mTab
							.getValue("UNITS_ADJUSTED_OFFPEAK_KWH").toString());
				} else {
					adjustedOffPeak_KWH = 0;
				}
				if (p_grdTab_mTab.getValue("UNITS_ADJUSTED_OFFPEAK_KVARH") != null) {
					adjustedOffPeak_KVARH = Double.parseDouble(p_grdTab_mTab
							.getValue("UNITS_ADJUSTED_OFFPEAK_KVARH")
							.toString());
				} else {
					adjustedOffPeak_KVARH = 0;
				}
				if (p_grdTab_mTab.getValue("UNITS_ADJUSTED_OFFPEAK_MDI") != null) {
					adjustedOffPeak_MDI = Double.parseDouble(p_grdTab_mTab
							.getValue("UNITS_ADJUSTED_OFFPEAK_MDI").toString());
				} else {
					adjustedOffPeak_MDI = 0;
				}
				if (p_grdTab_mTab.getValue("UNITS_ADJUSTED_PEAK_KWH") != null) {
					adjustedPeak_KWH = Double.parseDouble(p_grdTab_mTab
							.getValue("UNITS_ADJUSTED_PEAK_KWH").toString());
				} else {
					adjustedPeak_KWH = 0;
				}
				if (p_grdTab_mTab.getValue("UNITS_ADJUSTED_PEAK_KVARH") != null) {
					adjustedPeak_KVARH = Double.parseDouble(p_grdTab_mTab
							.getValue("UNITS_ADJUSTED_PEAK_KVARH").toString());
				} else {
					adjustedPeak_KVARH = 0;
				}
				if (p_grdTab_mTab.getValue("UNITS_ADJUSTED_PEAK_MDI") != null) {
					adjustedPeak_MDI = Double.parseDouble(p_grdTab_mTab
							.getValue("UNITS_ADJUSTED_PEAK_MDI").toString());
				} else {
					adjustedPeak_MDI = 0;
				}
				if (p_grdTab_mTab.getValue("UNITS_CHARGED_OFFPEAK_KWH") != null) {
					chargedOffPeak_KWH = Double.parseDouble(p_grdTab_mTab
							.getValue("UNITS_CHARGED_OFFPEAK_KWH").toString());
				} else {
					chargedOffPeak_KWH = 0;
				}
				if (p_grdTab_mTab.getValue("UNITS_CHARGED_OFFPEAK_KVARH") != null) {
					chargedOffPeak_KVARH = Double
							.parseDouble(p_grdTab_mTab.getValue(
									"UNITS_CHARGED_OFFPEAK_KVARH").toString());
				} else {
					chargedOffPeak_KVARH = 0;
				}
				if (p_grdTab_mTab.getValue("UNITS_CHARGED_OFFPEAK_MDI") != null) {
					chargedOffPeak_MDI = Double.parseDouble(p_grdTab_mTab
							.getValue("UNITS_CHARGED_OFFPEAK_MDI").toString());
				} else {
					chargedOffPeak_MDI = 0;
				}
				if (p_grdTab_mTab.getValue("UNITS_CHARGED_PEAK_KWH") != null) {
					chargedPeak_KWH = Double.parseDouble(p_grdTab_mTab
							.getValue("UNITS_CHARGED_PEAK_KWH").toString());
				} else {
					chargedPeak_KWH = 0;
				}
				if (p_grdTab_mTab.getValue("UNITS_CHARGED_PEAK_KVARH") != null) {
					chargedPeak_KVARH = Double.parseDouble(p_grdTab_mTab
							.getValue("UNITS_CHARGED_PEAK_KVARH").toString());
				} else {
					chargedPeak_KVARH = 0;
				}
				if (p_grdTab_mTab.getValue("UNITS_CHARGED_PEAK_MDI") != null) {
					chargedPeak_MDI = Double.parseDouble(p_grdTab_mTab
							.getValue("UNITS_CHARGED_PEAK_MDI").toString());
				} else {
					chargedPeak_MDI = 0;
				}

				// totalAdjusted = adjustedOffPeak_KWH + adjustedOffPeak_KVARH +
				// adjustedOffPeak_MDI + adjustedPeak_KWH + adjustedPeak_KVARH +
				// adjustedPeak_MDI;
				totalAdjusted = adjustedOffPeak_KWH + adjustedPeak_KWH;
				// totalCharged = chargedOffPeak_KWH + chargedOffPeak_KVARH +
				// chargedOffPeak_MDI + chargedPeak_KWH + chargedPeak_KVARH +
				// chargedPeak_MDI;
				totalCharged = chargedOffPeak_KWH + chargedPeak_KWH;

				System.out.println("chargedOffPeak_KWH ===== "
						+ chargedOffPeak_KWH);
				System.out.println("chargedPeak_KWH ===== " + chargedPeak_KWH);
				System.out.println("totalCharged ===== " + totalCharged);
				System.out.println("p_grdTab_mTab.getValue( ===== "
						+ p_grdTab_mTab.getValue("TOTAL_UNIT_ADJUSTED"));

				p_grdTab_mTab.setValue("TOTAL_UNIT_ADJUSTED",
						(double) totalAdjusted);
				p_grdTab_mTab.setValue("UNITS_CHARGED", (double) totalCharged);

				// p_grdTab_mTab.setValue("TOTAL_ADJUSTMENTS",p_grdTab_mTab.getValue("TOTAL_ADJUSTMENTS")==null?0:Double.parseDouble(p_grdTab_mTab.getValue("TOTAL_ADJUSTMENTS").toString())+((double)adjestedvalue));
			}
			if (int_cta_id_Ref == 1) {
				System.out.println(" cta with 1 is " + int_cta_id_Ref);
				if (p_grdTab_mTab.getValue("UNITS_ADJUSTED_OFFPEAK_KWH") != null) {
					adjustedOffPeak_KWH = Double.parseDouble(p_grdTab_mTab
							.getValue("UNITS_ADJUSTED_OFFPEAK_KWH").toString());
				} else {
					adjustedOffPeak_KWH = 0;
				}

				if (p_grdTab_mTab.getValue("UNITS_ADJUSTED_OFFPEAK_KVARH") != null) {
					adjustedOffPeak_KVARH = Double.parseDouble(p_grdTab_mTab
							.getValue("UNITS_ADJUSTED_OFFPEAK_KVARH")
							.toString());
				} else {
					adjustedOffPeak_KVARH = 0;
				}
				if (p_grdTab_mTab.getValue("UNITS_ADJUSTED_OFFPEAK_MDI") != null) {
					adjustedOffPeak_MDI = Double.parseDouble(p_grdTab_mTab
							.getValue("UNITS_ADJUSTED_OFFPEAK_MDI").toString());
				} else {
					adjustedOffPeak_MDI = 0;
				}
				if (p_grdTab_mTab.getValue("UNITS_ADJUSTED_PEAK_KWH") != null) {
					adjustedPeak_KWH = Double.parseDouble(p_grdTab_mTab
							.getValue("UNITS_ADJUSTED_PEAK_KWH").toString());
				} else {
					adjustedPeak_KWH = 0;
				}
				if (p_grdTab_mTab.getValue("UNITS_ADJUSTED_PEAK_KVARH") != null) {
					adjustedPeak_KVARH = Double.parseDouble(p_grdTab_mTab
							.getValue("UNITS_ADJUSTED_PEAK_KVARH").toString());
				} else {
					adjustedPeak_KVARH = 0;
				}
				if (p_grdTab_mTab.getValue("UNITS_ADJUSTED_PEAK_MDI") != null) {
					adjustedPeak_MDI = Double.parseDouble(p_grdTab_mTab
							.getValue("UNITS_ADJUSTED_PEAK_MDI").toString());
				} else {
					adjustedPeak_MDI = 0;
				}
				if (p_grdTab_mTab.getValue("UNITS_CHARGED_OFFPEAK_KWH") != null) {
					chargedOffPeak_KWH = Double.parseDouble(p_grdTab_mTab
							.getValue("UNITS_CHARGED_OFFPEAK_KWH").toString());
					System.out.println(" Units charege offPeak checking ....  "
							+ chargedOffPeak_KWH);
				} else {
					chargedOffPeak_KWH = 0;
				}
				if (p_grdTab_mTab.getValue("UNITS_CHARGED_OFFPEAK_KVARH") != null) {
					chargedOffPeak_KVARH = Double
							.parseDouble(p_grdTab_mTab.getValue(
									"UNITS_CHARGED_OFFPEAK_KVARH").toString());
				} else {
					chargedOffPeak_KVARH = 0;
				}
				if (p_grdTab_mTab.getValue("UNITS_CHARGED_OFFPEAK_MDI") != null) {
					chargedOffPeak_MDI = Double.parseDouble(p_grdTab_mTab
							.getValue("UNITS_CHARGED_OFFPEAK_MDI").toString());
				} else {
					chargedOffPeak_MDI = 0;
				}
				if (p_grdTab_mTab.getValue("UNITS_CHARGED_PEAK_KWH") != null) {
					chargedPeak_KWH = Double.parseDouble(p_grdTab_mTab
							.getValue("UNITS_CHARGED_PEAK_KWH").toString());
				} else {
					chargedPeak_KWH = 0;
				}
				if (p_grdTab_mTab.getValue("UNITS_CHARGED_PEAK_KVARH") != null) {
					chargedPeak_KVARH = Double.parseDouble(p_grdTab_mTab
							.getValue("UNITS_CHARGED_PEAK_KVARH").toString());
				} else {
					chargedPeak_KVARH = 0;
				}
				if (p_grdTab_mTab.getValue("UNITS_CHARGED_PEAK_MDI") != null) {
					chargedPeak_MDI = Double.parseDouble(p_grdTab_mTab
							.getValue("UNITS_CHARGED_PEAK_MDI").toString());
				} else {
					chargedPeak_MDI = 0;
				}
				// In Net metering case

				if (p_grdTab_mTab.getValue("UNITS_ADJUSTED_OFFPEAK_KWHNM") != null) {
					adjustedOffPeak_KWH_NM = Double.parseDouble(p_grdTab_mTab
							.getValue("UNITS_ADJUSTED_OFFPEAK_KWHNM")
							.toString());
				} else {
					adjustedOffPeak_KWH_NM = 0;
				}

				if (p_grdTab_mTab.getValue("UNITS_ADJUSTED_OFFPEAK_KVARHNM") != null) {
					adjustedOffPeak_KVARH_NM = Double.parseDouble(p_grdTab_mTab
							.getValue("UNITS_ADJUSTED_OFFPEAK_KVARHNM")
							.toString());
				} else {
					adjustedOffPeak_KVARH_NM = 0;
				}
				if (p_grdTab_mTab.getValue("UNITS_ADJUSTED_OFFPEAK_MDINM") != null) {
					adjustedOffPeak_MDI_NM = Double.parseDouble(p_grdTab_mTab
							.getValue("UNITS_ADJUSTED_OFFPEAK_MDINM")
							.toString());
				} else {
					adjustedOffPeak_MDI_NM = 0;
				}
				if (p_grdTab_mTab.getValue("UNITS_ADJUSTED_PEAK_KWHNM") != null) {
					adjustedPeak_KWH_NM = Double.parseDouble(p_grdTab_mTab
							.getValue("UNITS_ADJUSTED_PEAK_KWHNM").toString());
				} else {
					adjustedPeak_KWH_NM = 0;
				}
				if (p_grdTab_mTab.getValue("UNITS_ADJUSTED_PEAK_KVARHNM") != null) {
					adjustedPeak_KVARH_NM = Double
							.parseDouble(p_grdTab_mTab.getValue(
									"UNITS_ADJUSTED_PEAK_KVARHNM").toString());
				} else {
					adjustedPeak_KVARH_NM = 0;
				}
				if (p_grdTab_mTab.getValue("UNITS_ADJUSTED_PEAK_MDINM") != null) {
					adjustedPeak_MDI_NM = Double.parseDouble(p_grdTab_mTab
							.getValue("UNITS_ADJUSTED_PEAK_MDINM").toString());
				} else {
					adjustedPeak_MDI_NM = 0;
				}

				// end net metering case

				// totalAdjusted = adjustedOffPeak_KWH + adjustedOffPeak_KVARH +
				// adjustedOffPeak_MDI + adjustedPeak_KWH + adjustedPeak_KVARH +
				// adjustedPeak_MDI;
				totalAdjusted = adjustedOffPeak_KWH + adjustedPeak_KWH;
				// totalCharged = chargedOffPeak_KWH + chargedOffPeak_KVARH +
				// chargedOffPeak_MDI + chargedPeak_KWH + chargedPeak_KVARH +
				// chargedPeak_MDI;
				totalCharged = chargedOffPeak_KWH + chargedPeak_KWH;

				totalAdjusted_NM = adjustedOffPeak_KWH_NM + adjustedPeak_KWH_NM;

				System.out.println("Units adjusted ====== " + totalAdjusted);
				System.out.println("adjustedOffPeak_KWH ======== "
						+ adjustedOffPeak_KWH);
				System.out.println("adjustedPeak_KWH =========  "
						+ adjustedPeak_KWH);

				System.out.println("chargedOffPeak_KWH ===== "
						+ chargedOffPeak_KWH);
				System.out.println("chargedPeak_KWH ===== " + chargedPeak_KWH);
				System.out.println("totalCharged ===== " + totalCharged);
				System.out.println("p_grdTab_mTab.getValue( ===== "
						+ p_grdTab_mTab.getValue("TOTAL_UNIT_ADJUSTED"));

				p_grdTab_mTab.setValue("TOTAL_UNIT_ADJUSTED",
						(double) totalAdjusted);
				p_grdTab_mTab.setValue("TOTAL_UNIT_ADJUSTEDNM",
						(double) totalAdjusted_NM);
				p_grdTab_mTab.setValue("UNITS_CHARGED", (double) totalCharged);

				// p_grdTab_mTab.setValue("TOTAL_ADJUSTMENTS",p_grdTab_mTab.getValue("TOTAL_ADJUSTMENTS")==null?0:Double.parseDouble(p_grdTab_mTab.getValue("TOTAL_ADJUSTMENTS").toString())+((double)adjestedvalue));
			}

		} catch (Exception e) {
			e.printStackTrace();
			return "";
		}

		// GridTabUtil.refreshTab(p_grdTab_mTab, 6);
		return "";
	}// end of method

	public String pbl_str_SetTotalUnits_netMetering(Properties p_ctx,
			int p_int_WindowNo, GridTab p_grdTab_mTab,
			GridField p_grdFld_mField, Object p_obj_value) {
		System.out.println("@{}{}{}{}{}}{}  Set Total Export Units call out :"
				+ p_obj_value);

		try {
			double adjustedOffPeak_KWH = 0;
			double adjustedOffPeak_KVARH = 0;
			double adjustedOffPeak_MDI = 0;
			double adjustedPeak_KWH = 0;
			double adjustedPeak_KVARH = 0;
			double adjustedPeak_MDI = 0;
			double chargedOffPeak_KWH = 0;
			double chargedOffPeak_KVARH = 0;
			double chargedOffPeak_MDI = 0;
			double chargedPeak_KWH = 0;
			double chargedPeak_KVARH = 0;
			double chargedPeak_MDI = 0;
			double totalAdjusted = 0;
			double totalCharged = 0;

			if (p_grdTab_mTab.getValue("UNITS_ADJUSTED_OFFPEAK_KWHNM") != null) {
				adjustedOffPeak_KWH = Double.parseDouble(p_grdTab_mTab
						.getValue("UNITS_ADJUSTED_OFFPEAK_KWHNM").toString());
			} else {
				adjustedOffPeak_KWH = 0;
			}
			if (p_grdTab_mTab.getValue("UNITS_ADJUSTED_OFFPEAK_KVARHNM") != null) {
				adjustedOffPeak_KVARH = Double.parseDouble(p_grdTab_mTab
						.getValue("UNITS_ADJUSTED_OFFPEAK_KVARHNM").toString());
			} else {
				adjustedOffPeak_KVARH = 0;
			}
			if (p_grdTab_mTab.getValue("UNITS_ADJUSTED_OFFPEAK_MDINM") != null) {
				adjustedOffPeak_MDI = Double.parseDouble(p_grdTab_mTab
						.getValue("UNITS_ADJUSTED_OFFPEAK_MDINM").toString());
			} else {
				adjustedOffPeak_MDI = 0;
			}
			if (p_grdTab_mTab.getValue("UNITS_ADJUSTED_PEAK_KWHNM") != null) {
				adjustedPeak_KWH = Double.parseDouble(p_grdTab_mTab.getValue(
						"UNITS_ADJUSTED_PEAK_KWHNM").toString());
			} else {
				adjustedPeak_KWH = 0;
			}
			if (p_grdTab_mTab.getValue("UNITS_ADJUSTED_PEAK_KVARHNM") != null) {
				adjustedPeak_KVARH = Double.parseDouble(p_grdTab_mTab.getValue(
						"UNITS_ADJUSTED_PEAK_KVARHNM").toString());
			} else {
				adjustedPeak_KVARH = 0;
			}
			if (p_grdTab_mTab.getValue("UNITS_ADJUSTED_PEAK_MDINM") != null) {
				adjustedPeak_MDI = Double.parseDouble(p_grdTab_mTab.getValue(
						"UNITS_ADJUSTED_PEAK_MDINM").toString());
			} else {
				adjustedPeak_MDI = 0;
			}
			if (p_grdTab_mTab.getValue("UNITS_CHARGED_OFFPEAK_KWHNM") != null) {
				chargedOffPeak_KWH = Double.parseDouble(p_grdTab_mTab.getValue(
						"UNITS_CHARGED_OFFPEAK_KWHNM").toString());
			} else {
				chargedOffPeak_KWH = 0;
			}
			if (p_grdTab_mTab.getValue("UNITS_CHARGED_OFFPEAK_KVARHNM") != null) {
				chargedOffPeak_KVARH = Double.parseDouble(p_grdTab_mTab
						.getValue("UNITS_CHARGED_OFFPEAK_KVARHNM").toString());
			} else {
				chargedOffPeak_KVARH = 0;
			}
			if (p_grdTab_mTab.getValue("UNITS_CHARGED_OFFPEAK_MDINM") != null) {
				chargedOffPeak_MDI = Double.parseDouble(p_grdTab_mTab.getValue(
						"UNITS_CHARGED_OFFPEAK_MDINM").toString());
			} else {
				chargedOffPeak_MDI = 0;
			}
			if (p_grdTab_mTab.getValue("UNITS_CHARGED_PEAK_KWHNM") != null) {
				chargedPeak_KWH = Double.parseDouble(p_grdTab_mTab.getValue(
						"UNITS_CHARGED_PEAK_KWHNM").toString());
			} else {
				chargedPeak_KWH = 0;
			}
			if (p_grdTab_mTab.getValue("UNITS_CHARGED_PEAK_KVARHNM") != null) {
				chargedPeak_KVARH = Double.parseDouble(p_grdTab_mTab.getValue(
						"UNITS_CHARGED_PEAK_KVARHNM").toString());
			} else {
				chargedPeak_KVARH = 0;
			}
			if (p_grdTab_mTab.getValue("UNITS_CHARGED_PEAK_MDINM") != null) {
				chargedPeak_MDI = Double.parseDouble(p_grdTab_mTab.getValue(
						"UNITS_CHARGED_PEAK_MDINM").toString());
			} else {
				chargedPeak_MDI = 0;
			}

			// totalAdjusted = adjustedOffPeak_KWH + adjustedOffPeak_KVARH +
			// adjustedOffPeak_MDI + adjustedPeak_KWH + adjustedPeak_KVARH +
			// adjustedPeak_MDI;
			totalAdjusted = adjustedOffPeak_KWH + adjustedPeak_KWH;
			// totalCharged = chargedOffPeak_KWH + chargedOffPeak_KVARH +
			// chargedOffPeak_MDI + chargedPeak_KWH + chargedPeak_KVARH +
			// chargedPeak_MDI;
			totalCharged = chargedOffPeak_KWH + chargedPeak_KWH;
			p_grdTab_mTab.setValue("TOTAL_UNIT_ADJUSTEDNM",
					(double) totalAdjusted);
			p_grdTab_mTab.setValue("UNITS_CHARGEDNM", (double) totalCharged);

			// p_grdTab_mTab.setValue("TOTAL_ADJUSTMENTS",p_grdTab_mTab.getValue("TOTAL_ADJUSTMENTS")==null?0:Double.parseDouble(p_grdTab_mTab.getValue("TOTAL_ADJUSTMENTS").toString())+((double)adjestedvalue));

		} catch (Exception e) {
			e.printStackTrace();
			return "";
		}

		// GridTabUtil.refreshTab(p_grdTab_mTab, 6);
		return "";
	}// end of method

	// ################################################################################//
	// ///////////**************** Amount Adjusted Callout
	// ****************/////////////
	// ###############################################################################//

	public String pbl_str_SetTotalUnits_RetsetReqField(Properties p_ctx,
			int p_int_WindowNo, GridTab p_grdTab_mTab,
			GridField p_grdFld_mField, Object p_obj_value) {
		System.out.println("@{}{}{}{}{}}{} Set Total Units call out1  :"
				+ p_obj_value);
		System.out
				.println(" Call out by Najib Ullah  ----------  Starging here  ");

		System.out
				.println(" Call out by Najib Ullah 1 ----------  Starging here  ");
		int header_id = Integer.parseInt(p_grdTab_mTab.getValue(
				"CU_NAMECONTACTS_DETAIL_ID").toString());
		System.out.println("header_id:  " + header_id);

		try {
			double adjustedOffPeak_KWH = 0;
			double adjustedOffPeak_KVARH = 0;
			double adjustedOffPeak_MDI = 0;
			double adjustedPeak_KWH = 0;
			double adjustedPeak_KVARH = 0;
			double adjustedPeak_MDI = 0;
			double chargedOffPeak_KWH = 0;
			double chargedOffPeak_KVARH = 0;
			double chargedOffPeak_MDI = 0;
			double chargedPeak_KWH = 0;
			double chargedPeak_KVARH = 0;
			double chargedPeak_MDI = 0;
			double totalAdjusted = 0;
			double totalCharged = 0;

			if (p_grdTab_mTab.getValue("UNITS_ADJUSTED_OFFPEAK_KWH") != null) {
				adjustedOffPeak_KWH = Double.parseDouble(p_grdTab_mTab
						.getValue("UNITS_ADJUSTED_OFFPEAK_KWH").toString());
			} else {
				adjustedOffPeak_KWH = 0;
			}
			if (p_grdTab_mTab.getValue("UNITS_ADJUSTED_OFFPEAK_KVARH") != null) {
				adjustedOffPeak_KVARH = Double.parseDouble(p_grdTab_mTab
						.getValue("UNITS_ADJUSTED_OFFPEAK_KVARH").toString());
			} else {
				adjustedOffPeak_KVARH = 0;
			}
			if (p_grdTab_mTab.getValue("UNITS_ADJUSTED_OFFPEAK_MDI") != null) {
				adjustedOffPeak_MDI = Double.parseDouble(p_grdTab_mTab
						.getValue("UNITS_ADJUSTED_OFFPEAK_MDI").toString());
			} else {
				adjustedOffPeak_MDI = 0;
			}
			if (p_grdTab_mTab.getValue("UNITS_ADJUSTED_PEAK_KWH") != null) {
				adjustedPeak_KWH = Double.parseDouble(p_grdTab_mTab.getValue(
						"UNITS_ADJUSTED_PEAK_KWH").toString());
			} else {
				adjustedPeak_KWH = 0;
			}
			if (p_grdTab_mTab.getValue("UNITS_ADJUSTED_PEAK_KVARH") != null) {
				adjustedPeak_KVARH = Double.parseDouble(p_grdTab_mTab.getValue(
						"UNITS_ADJUSTED_PEAK_KVARH").toString());
			} else {
				adjustedPeak_KVARH = 0;
			}
			if (p_grdTab_mTab.getValue("UNITS_ADJUSTED_PEAK_MDI") != null) {
				adjustedPeak_MDI = Double.parseDouble(p_grdTab_mTab.getValue(
						"UNITS_ADJUSTED_PEAK_MDI").toString());
			} else {
				adjustedPeak_MDI = 0;
			}
			if (p_grdTab_mTab.getValue("UNITS_CHARGED_OFFPEAK_KWH") != null) {
				chargedOffPeak_KWH = Double.parseDouble(p_grdTab_mTab.getValue(
						"UNITS_CHARGED_OFFPEAK_KWH").toString());
			} else {
				chargedOffPeak_KWH = 0;
			}
			if (p_grdTab_mTab.getValue("UNITS_CHARGED_OFFPEAK_KVARH") != null) {
				chargedOffPeak_KVARH = Double.parseDouble(p_grdTab_mTab
						.getValue("UNITS_CHARGED_OFFPEAK_KVARH").toString());
			} else {
				chargedOffPeak_KVARH = 0;
			}
			if (p_grdTab_mTab.getValue("UNITS_CHARGED_OFFPEAK_MDI") != null) {
				chargedOffPeak_MDI = Double.parseDouble(p_grdTab_mTab.getValue(
						"UNITS_CHARGED_OFFPEAK_MDI").toString());
			} else {
				chargedOffPeak_MDI = 0;
			}
			if (p_grdTab_mTab.getValue("UNITS_CHARGED_PEAK_KWH") != null) {
				chargedPeak_KWH = Double.parseDouble(p_grdTab_mTab.getValue(
						"UNITS_CHARGED_PEAK_KWH").toString());
			} else {
				chargedPeak_KWH = 0;
			}
			if (p_grdTab_mTab.getValue("UNITS_CHARGED_PEAK_KVARH") != null) {
				chargedPeak_KVARH = Double.parseDouble(p_grdTab_mTab.getValue(
						"UNITS_CHARGED_PEAK_KVARH").toString());
			} else {
				chargedPeak_KVARH = 0;
			}
			if (p_grdTab_mTab.getValue("UNITS_CHARGED_PEAK_MDI") != null) {
				chargedPeak_MDI = Double.parseDouble(p_grdTab_mTab.getValue(
						"UNITS_CHARGED_PEAK_MDI").toString());
			} else {
				chargedPeak_MDI = 0;
			}

			// totalAdjusted = adjustedOffPeak_KWH + adjustedOffPeak_KVARH +
			// adjustedOffPeak_MDI + adjustedPeak_KWH + adjustedPeak_KVARH +
			// adjustedPeak_MDI;
			totalAdjusted = adjustedOffPeak_KWH + adjustedPeak_KWH;
			// totalCharged = chargedOffPeak_KWH + chargedOffPeak_KVARH +
			// chargedOffPeak_MDI + chargedPeak_KWH + chargedPeak_KVARH +
			// chargedPeak_MDI;
			totalCharged = chargedOffPeak_KWH + chargedPeak_KWH;
			p_grdTab_mTab.setValue("TOTAL_UNIT_ADJUSTED",
					(double) totalAdjusted);
			p_grdTab_mTab.setValue("UNITS_CHARGED", (double) totalCharged);

			// p_grdTab_mTab.setValue("TOTAL_ADJUSTMENTS",p_grdTab_mTab.getValue("TOTAL_ADJUSTMENTS")==null?0:Double.parseDouble(p_grdTab_mTab.getValue("TOTAL_ADJUSTMENTS").toString())+((double)adjestedvalue));

			// Set with zo all value by Najib uLLah
			// Statement stm=DB.createStatement();
			// String Query = "update cp_category set \n "
			// +" SALESTAX = 0,GST = 0,ELECTRICITY_DUTY = 0,NJSURCHARGE = 0,METER_RENT = 0, \n"
			// +" GSTSUBSIDY = 0,SERVICE_RENT = 0,VARIABLE_CHARGES = 0,FIXED_CHARGES = 0,LPFPANELTY = 0,\n "
			// +" SEASONAL_CHARGES = 0,WHITAX = 0,LPSURCHARGE = 0,SALESTAX_TB = 0,GST_TB = 0,ELECTRICITY_DUTY_TB = 0,\n "
			// +" NJSURCHARGE_TB = 0,METER_RENT_TB = 0,GSTSUBSIDY_TB = 0,SERVICE_RENT_TB = 0,VARIABLE_CHARGES_TB = 0, \n"
			// +" FIXED_CHARGES_TB = 0,LPFPANELTY_TB = 0,SEASONAL_CHARGES_TB = 0,WHITAX_TB = 0,LPSURCHARGE_TB = 0, \n"
			// +" SALESTAX_ADJ = 0,GST_ADJ = 0,ELECTRICITY_DUTY_ADJ = 0,NJSURCHARGE_ADJ = 0,METER_RENT_ADJ = 0,GSTSUBSIDY_ADJ = 0,\n "
			// +" SERVICE_RENT_ADJ = 0,VARIABLE_CHARGES_ADJ = 0,FIXED_CHARGES_ADJ = 0,LPFPANELTY_ADJ = 0,SEASONAL_CHARGES_ADJ = 0, \n"
			// +" WHITAX_ADJ = 0,LPSURCHARGE_ADJ = 0,TOTAL_ADJUSTMENT = 0,VARIABLE_TB = 0,FIXED_TB = 0,VARIABLE_ADJ = 0,FIXED_ADJ = 0,\n "
			// +" EMPTY = 0,VARIABLE = 0,FIXED = 0,EQ_SURCHARGE = 0,EITTAX_ADJ = 0,F_TAX = 0,ADV_IT = 0,ST_RETAILER = 0,IT_STEALMELTERS = 0,\n "
			// +" DSSUR = 0,UOFSUR = 0,FCSUR = 0,TRSUR = 0,AGR_TARIFF_SUBSIDY = 0,AGR_FIXCHARGE_SUBSIDY = 0,AGR_GST_SUBSIDY = 0, \n"
			// +" REBATE = 0,ADDITIONAL_SALES_TAX = 0,ZRIR_VAR = 0,ZRIR_FIX = 0,ZRIR_FC = 0,ZRIR_NJS = 0,ZRIR_SEASIONAL = 0,ISP_2019 = 0,INETR_DISCO_TRF_R = 0 , AQTA = 0 \n "
			// +" where CU_NAMECONTACTS_DETAIL_ID = "+header_id+" ";
			// stm.executeUpdate(Query);
			// // ResultSet rst_RS =
			// pbl_cls_DBChecks.pbl_stc_rst_executeQuery(Query);
			// System.out.println("@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@ Query 1 ==="+Query);
			// GridTabUtil.refreshTab(p_grdTab_mTab, 3);

			// end set with zero all value by Najib ullah

		} catch (Exception e) {
			e.printStackTrace();
			return "";
		}

		// GridTabUtil.refreshTab(p_grdTab_mTab, 3);
		// GridTabUtil.refreshTab(p_grdTab_mTab, 6);
		// System.out.println(" Call out by Najib Ullah  ----------  Ending here  ")
		// ;
		return "";

		// adding reset all value by Najib Ullah 2019-07-26
		// if (p_obj_value==null)
		// {
		// return "";
		//
		// }
		//
		// try
		//
		// {
		// int
		// header_id=Integer.parseInt(p_grdTab_mTab.getValue("CU_NAMECONTACTS_DETAIL_ID").toString());
		// System.out.println("header_id:  "+header_id);
		// Statement stm=DB.createStatement();
		//
		// /*String Query =
		// "update cp_category set ELECTRICITY_DUTY_ADJ = 0, ADV_IT = 0 , REBATE = 0 ,FCSUR =0 ,AGR_TARIFF_SUBSIDY = 0 , AGR_FIXCHARGE_SUBSIDY = 0 , AGR_GST_SUBSIDY =0 , ADDITIONAL_SALES_TAX = 0 , ZRIR_VAR =0 ,ZRIR_FIX =0 , ZRIR_FC =0 , ZRIR_NJS= 0 ,ZRIR_SEASIONAL =0 , ISP_2019 =0 , INETR_DISCO_TRF_R =0 , ADJ_NOTE_NO = null , ADJ_DATE = null , DET_CATEGORY = null ,"
		// +
		// "GST_ADJ = 0, GSTSUBSIDY_ADJ = 0, NJSURCHARGE_ADJ = 0, VARIABLE_CHARGES_ADJ = 0,TOTAL_ADJUSTMENT = 0 , EMPTY = 0 ,"+
		// "WHITAX_ADJ = 0, SALESTAX_ADJ = 0, SEASONAL_CHARGES_ADJ = 0,EQ_SURCHARGE = 0, METER_RENT_ADJ = 0, SERVICE_RENT_ADJ = 0 ,FIXED_CHARGES_ADJ = 0,LPFPANELTY_ADJ =0, LPSURCHARGE_ADJ =0 where CU_NAMECONTACTS_DETAIL_ID = "+header_id+" ";
		// */
		// String Query = "update cp_category set \n "
		// +" SALESTAX = 0,GST = 0,ELECTRICITY_DUTY = 0,NJSURCHARGE = 0,METER_RENT = 0, \n"
		// +" GSTSUBSIDY = 0,SERVICE_RENT = 0,VARIABLE_CHARGES = 0,FIXED_CHARGES = 0,LPFPANELTY = 0,\n "
		// +" SEASONAL_CHARGES = 0,WHITAX = 0,LPSURCHARGE = 0,SALESTAX_TB = 0,GST_TB = 0,ELECTRICITY_DUTY_TB = 0,\n "
		// +" NJSURCHARGE_TB = 0,METER_RENT_TB = 0,GSTSUBSIDY_TB = 0,SERVICE_RENT_TB = 0,VARIABLE_CHARGES_TB = 0, \n"
		// +" FIXED_CHARGES_TB = 0,LPFPANELTY_TB = 0,SEASONAL_CHARGES_TB = 0,WHITAX_TB = 0,LPSURCHARGE_TB = 0, \n"
		// +" SALESTAX_ADJ = 0,GST_ADJ = 0,ELECTRICITY_DUTY_ADJ = 0,NJSURCHARGE_ADJ = 0,METER_RENT_ADJ = 0,GSTSUBSIDY_ADJ = 0,\n "
		// +" SERVICE_RENT_ADJ = 0,VARIABLE_CHARGES_ADJ = 0,FIXED_CHARGES_ADJ = 0,LPFPANELTY_ADJ = 0,SEASONAL_CHARGES_ADJ = 0, \n"
		// +" WHITAX_ADJ = 0,LPSURCHARGE_ADJ = 0,TOTAL_ADJUSTMENT = 0,VARIABLE_TB = 0,FIXED_TB = 0,VARIABLE_ADJ = 0,FIXED_ADJ = 0,\n "
		// +" EMPTY = 0,VARIABLE = 0,FIXED = 0,EQ_SURCHARGE = 0,EITTAX_ADJ = 0,F_TAX = 0,ADV_IT = 0,ST_RETAILER = 0,IT_STEALMELTERS = 0,\n "
		// +" DSSUR = 0,UOFSUR = 0,FCSUR = 0,TRSUR = 0,AGR_TARIFF_SUBSIDY = 0,AGR_FIXCHARGE_SUBSIDY = 0,AGR_GST_SUBSIDY = 0, \n"
		// +" REBATE = 0,ADDITIONAL_SALES_TAX = 0,ZRIR_VAR = 0,ZRIR_FIX = 0,ZRIR_FC = 0,ZRIR_NJS = 0,ZRIR_SEASIONAL = 0,ISP_2019 = 0,INETR_DISCO_TRF_R = 0 , AQTA = 0 \n "
		// +" where CU_NAMECONTACTS_DETAIL_ID = "+header_id+" ";
		// stm.executeUpdate(Query);
		// // ResultSet rst_RS =
		// pbl_cls_DBChecks.pbl_stc_rst_executeQuery(Query);
		// System.out.println("@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@ Query 1 ==="+Query);
		// GridTabUtil.refreshTab(p_grdTab_mTab, 3);
		//
		//
		// }catch(Exception e)
		// {
		// e.printStackTrace();
		// return "";
		// }
		//

		// End adding reset all value by Najib Ullah 2019-07-26

		// GridTabUtil.refreshTab(p_grdTab_mTab, 6);
		// return "";
	}// end of method
	

	public String pbl_str_FPA_bill_AdjAmount (Properties p_ctx, int p_int_WindowNo,
			GridTab p_grdTab_mTab, GridField p_grdFld_mField, Object p_obj_value){


		System.out.println(" @{}{}{}{}{}}{} Total Units Adjusted call out :"
				+ p_obj_value);

		System.out.println(" FPA Calculation started here......  ");

		try {

			double  douFPA_FPA_TOTAL = 0 ;
			double  douTOTAL_ADJUSTMENT = 0 ;



			double total_adjFPA_plus_billadj = 0;

			if (p_grdTab_mTab.getValue("FPA_TOTAL") != null) {
				douFPA_FPA_TOTAL = Double.parseDouble(p_grdTab_mTab.getValue(
						"FPA_TOTAL").toString());
			} else {
				douFPA_FPA_TOTAL = 0;
			}


			if (p_grdTab_mTab.getValue("TOTAL_ADJUSTMENT") != null) {
				douTOTAL_ADJUSTMENT = Double.parseDouble(p_grdTab_mTab.getValue(
						"TOTAL_ADJUSTMENT").toString());
			} else {
				douTOTAL_ADJUSTMENT = 0;
			}



			total_adjFPA_plus_billadj = douFPA_FPA_TOTAL+douTOTAL_ADJUSTMENT;

			System.out.println("total_adj  FPA *******   " + total_adjFPA_plus_billadj);

			p_grdTab_mTab.setValue("FPA_BILL_ADJ_TOTAL", (double) total_adjFPA_plus_billadj);

		} catch (Exception e) {
			e.printStackTrace();
			return "";
		}

		return "";	

	}
	
	
	public String pbl_str_FPAAdjAmount (Properties p_ctx, int p_int_WindowNo,
			GridTab p_grdTab_mTab, GridField p_grdFld_mField, Object p_obj_value){

		System.out.println(" @{}{}{}{}{}}{} Total Units Adjusted call out :"
				+ p_obj_value);
		
		System.out.println(" FPA Calculation started here..........  ");

		try {


			double  douFPA_ETAX = 0 ;
			double  douFPA_GST = 0 ;
			double  douFPA_VC = 0 ;
			double  douFPA_ED = 0 ;
//			double  douFPA_EQSUR = 0 ;
			double  douFPA_FTAX = 0 ;
			double  douFPA_STR = 0 ;
//			double  douFPA_PAGS = 0 ;
			double  douFPA_IT = 0 ;
			double  douFPA_AITAX = 0 ;
//			double  douFPA_ZRIR_Var = 0 ;
			double total_adjFPA = 0;

			if (p_grdTab_mTab.getValue("FPA_ETAX") != null) {
				douFPA_ETAX = Double.parseDouble(p_grdTab_mTab.getValue(
						"FPA_ETAX").toString());
			} else {
				douFPA_ETAX = 0;
			}

			if (p_grdTab_mTab.getValue("FPA_GST") != null) {
				douFPA_GST = Double.parseDouble(p_grdTab_mTab.getValue(
						"FPA_GST").toString());
			} else {
				douFPA_GST = 0;
			}
			if (p_grdTab_mTab.getValue("FPA_VC") != null) {
				douFPA_VC = Double.parseDouble(p_grdTab_mTab.getValue(
						"FPA_VC").toString());
			} else {
				douFPA_VC = 0;
			}
			if (p_grdTab_mTab.getValue("FPA_ED") != null) {
				douFPA_ED = Double.parseDouble(p_grdTab_mTab.getValue(
						"FPA_ED").toString());
			} else {
				douFPA_ED = 0;
			}
			

			if (p_grdTab_mTab.getValue("FPA_FTAX") != null) {
				douFPA_FTAX = Double.parseDouble(p_grdTab_mTab.getValue(
						"FPA_FTAX").toString());
			} else {
				douFPA_FTAX = 0;
			}


			if (p_grdTab_mTab.getValue("FPA_STR") != null) {
				douFPA_STR = Double.parseDouble(p_grdTab_mTab.getValue(
						"FPA_STR").toString());
			} else {
				douFPA_STR = 0;
			}

			
			if (p_grdTab_mTab.getValue("FPA_IT") != null) {
				douFPA_IT = Double.parseDouble(p_grdTab_mTab.getValue(
						"FPA_IT").toString());
			} else {
				douFPA_IT = 0;
			}
			if (p_grdTab_mTab.getValue("FPA_AITAX") != null) {
				douFPA_AITAX = Double.parseDouble(p_grdTab_mTab.getValue(
						"FPA_AITAX").toString());
			} else {
				douFPA_AITAX = 0;
			}
			

			total_adjFPA = douFPA_ETAX+douFPA_GST+douFPA_VC+douFPA_ED+douFPA_FTAX+douFPA_STR+douFPA_IT+
					douFPA_AITAX;

			System.out.println("total_adj  FPA ******   " + total_adjFPA);

			p_grdTab_mTab.setValue("FPA_TOTAL", (double) total_adjFPA);

		} catch (Exception e) {
			e.printStackTrace();
			return "";
		}

		return "";

	}
	

	// ################################################################################//
	// ///////////**************** Amount Adjusted Callout
	// ****************/////////////
	// ###############################################################################//

	public String pbl_str_amountAdjusted(Properties p_ctx, int p_int_WindowNo,
			GridTab p_grdTab_mTab, GridField p_grdFld_mField, Object p_obj_value) {
		System.out.println(" @{}{}{}{}{}}{} Total Units Adjusted call out :"
				+ p_obj_value);
		
//		System.out.println(" @{}{}{}{}{}}{} Total Units Adjusted call out :"
//				+ p_obj_value);
		
		try {
			
		    int int_rec_id = 0 ;
//		    int int_TARIFF_CODE  = 0 ;
//		    int int_SCC_CODE  = 0 ;
//		    int int_ED  = 0 ;
//		    int int_GDC_ID  = 0 ;
		    
		    
		    
			double total_adj = 0;
			double dbl_REBATE = 0;

			double subsidyTotal = 0;
			double salesTax = 0;
			double additional_sales_tax = 0;
			double gst = 0;
			double electrictyDuty = 0;
			double NJSurcharge = 0;
			double meterRent = 0;
			double gstSubsidy = 0;
			double serviceRent = 0;
			double virableCharges = 0;
			double fixedCharges = 0;
			double lpfPanelty = 0;
			double seasonalCharges = 0;
			double WHITax = 0;
			double EITTax = 0;
			double FTax = 0;
			double lpSurcharge = 0;
			double variable = 0;
			double fixed = 0;
			double EQ_Sur = 0;
			double adv_it = 0;
			double st_retailer = 0;
			double it_stealmelters = 0;
			double dbl_dssur = 0;
			double dbl_uofsur = 0;
			// adding by AQ 7/2/15
			double dbl_fcsur = 0;
			double dbl_trsur = 0;
			double dbl_aqta = 0;
			double dbl_aqta2 = 0;
			double dbl_aqta3 = 0;
			double dbl_aqta4 = 0;
			double dbl_aqta5 = 0;
			double dbl_aqta7 = 0;
			double dbl_admc = 0;
			double dbl_upsp = 0;
			double dbl_AgrTrf_subsidy = 0;
			double dbl_AgrGST_subsidy = 0;
			double dbl_AgrFix_subsidy = 0;
			// Adding Najib ullah 2019-02-20
			double dbl_ZRIR_VAR = 0, dbl_ZRIR_FIX = 0, dbl_ZRIR_NJS = 0, dbl_ZRIR_SEASIONAL = 0, dbl_ZRIR_FC = 0;
			double dbl_ZRIR_AQTA1 = 0 ,dbl_ZRIR_AQTA2 = 0 , dbl_ZRIR_AQTA3 = 0 ,dbl_ZRIR_AQTA4 = 0 ,dbl_ZRIR_AQTA5 = 0,dbl_ZRIR_AQTA7 = 0, dbl_ZRIR_ADMC = 0 ;
			double dbl_ISP2_TARIFF_DIFF =0 ; 
			double dbl_ISP2_RELIEF =0 ;
			double dbl_PMREL22  =0 ;
			
			double   dbl_WDI25_VAR = 0 ;
			double   dbl_WDI25_FCSUR = 0 ;
			double   dbl_WDI25_AQTA = 0 ;
			
			double dbl_ISP2_DISCOUNT=0 ;
			double dbl_ISP2_AQTA3 =0 ;
			double dbl_ISP2_AQTA4 =0 ;
			double dbl_ISP2_AQTA5 =0 ;
			double dbl_ISP2_AQTA7 =0 ;
			double dbl_UMPL_VAR = 0 ;
			double dbl_UMPL_AQTA = 0 ;
			double dbl_UMPL_AQTA7 = 0 ;

			// double adjestedvalue =
			// Double.parseDouble(p_obj_value.toString());

			if (p_grdTab_mTab.getValue("SALESTAX_ADJ") != null) {
				salesTax = Double.parseDouble(p_grdTab_mTab.getValue(
						"SALESTAX_ADJ").toString());
			} else {
				salesTax = 0;
			}

			if (p_grdTab_mTab.getValue("ADDITIONAL_SALES_TAX") != null) {
				additional_sales_tax = Double.parseDouble(p_grdTab_mTab
						.getValue("ADDITIONAL_SALES_TAX").toString());
			} else {
				additional_sales_tax = 0;
			}

			if (p_grdTab_mTab.getValue("GST_ADJ") != null) {
				gst = Double.parseDouble(p_grdTab_mTab.getValue("GST_ADJ")
						.toString());
			} else {
				gst = 0;
			}
			if (p_grdTab_mTab.getValue("ELECTRICITY_DUTY_ADJ") != null) {
				electrictyDuty = Double.parseDouble(p_grdTab_mTab.getValue(
						"ELECTRICITY_DUTY_ADJ").toString());
			} else {
				electrictyDuty = 0;
			}
			if (p_grdTab_mTab.getValue("NJSURCHARGE_ADJ") != null) {
				NJSurcharge = Double.parseDouble(p_grdTab_mTab.getValue(
						"NJSURCHARGE_ADJ").toString());
			} else {
				NJSurcharge = 0;
			}
			if (p_grdTab_mTab.getValue("METER_RENT_ADJ") != null) {
				meterRent = Double.parseDouble(p_grdTab_mTab.getValue(
						"METER_RENT_ADJ").toString());
			} else {
				meterRent = 0;
			}
			if (p_grdTab_mTab.getValue("GSTSUBSIDY_ADJ") != null) {
				gstSubsidy = Double.parseDouble(p_grdTab_mTab.getValue(
						"GSTSUBSIDY_ADJ").toString());
			} else {
				gstSubsidy = 0;
			}
			if (p_grdTab_mTab.getValue("SERVICE_RENT_ADJ") != null) {
				serviceRent = Double.parseDouble(p_grdTab_mTab.getValue(
						"SERVICE_RENT_ADJ").toString());
			} else {
				serviceRent = 0;
			}
			if (p_grdTab_mTab.getValue("VARIABLE_CHARGES_ADJ") != null) {
				virableCharges = Double.parseDouble(p_grdTab_mTab.getValue(
						"VARIABLE_CHARGES_ADJ").toString());
			} else {
				virableCharges = 0;
			}
			if (p_grdTab_mTab.getValue("FIXED_CHARGES_ADJ") != null) {
				fixedCharges = Double.parseDouble(p_grdTab_mTab.getValue(
						"FIXED_CHARGES_ADJ").toString());
			} else {
				fixedCharges = 0;
			}
			if (p_grdTab_mTab.getValue("LPFPANELTY_ADJ") != null) {
				lpfPanelty = Double.parseDouble(p_grdTab_mTab.getValue(
						"LPFPANELTY_ADJ").toString());
			} else {
				lpfPanelty = 0;
			}
			if (p_grdTab_mTab.getValue("SEASONAL_CHARGES_ADJ") != null) {
				seasonalCharges = Double.parseDouble(p_grdTab_mTab.getValue(
						"SEASONAL_CHARGES_ADJ").toString());
			} else {
				seasonalCharges = 0;
			}
			if (p_grdTab_mTab.getValue("WHITAX_ADJ") != null) {
				WHITax = Double.parseDouble(p_grdTab_mTab
						.getValue("WHITAX_ADJ").toString());
			} else {
				WHITax = 0;
			}

			// /////////////////////////////////////////////////////////////////////////
			// //BY: AHMAD SHEERAZ
			// //DATED: 10-07-13
			// //UPDATE: ADD EITTax Adjustment field similar to WithHolding
			// income tax field
			// /////////////////////////////////////////////////////////////////////////

			if (p_grdTab_mTab.getValue("EITTAX_ADJ") != null) {
				EITTax = Double.parseDouble(p_grdTab_mTab
						.getValue("EITTAX_ADJ").toString());
			} else {
				EITTax = 0;
			}
			// ///////////////////////////////////END
			// UPDATE////////////////////////////
			// //DATED: 19-09-13
			// //UPDATE: ADD Component similar to ETax.
			// /////////////////////////////////////////////////////////////////////////

			if (p_grdTab_mTab.getValue("F_TAX") != null) {
				FTax = Double.parseDouble(p_grdTab_mTab.getValue("F_TAX")
						.toString());
			} else {
				FTax = 0;
			}
			// ///////////////////////////////////END
			// UPDATE////////////////////////////

			if (p_grdTab_mTab.getValue("LPSURCHARGE_ADJ") != null) {
				lpSurcharge = Double.parseDouble(p_grdTab_mTab.getValue(
						"LPSURCHARGE_ADJ").toString());
			} else {
				lpSurcharge = 0;
			}
			if (p_grdTab_mTab.getValue("EQ_SURCHARGE") != null) {
				EQ_Sur = Double.parseDouble(p_grdTab_mTab.getValue(
						"EQ_SURCHARGE").toString());
			} else {
				EQ_Sur = 0;
			}
			if (p_grdTab_mTab.getValue("VARIABLE_ADJ") != null) {
				variable = Double.parseDouble(p_grdTab_mTab.getValue(
						"VARIABLE_ADJ").toString());
			} else {
				variable = 0;
			}
			// ........................................
			// ........ By Abdul Qayyum ...............
			// ........................................
			if (p_grdTab_mTab.getValue("ADV_IT") != null) {
				adv_it = Double.parseDouble(p_grdTab_mTab.getValue("ADV_IT")
						.toString());
			} else {
				adv_it = 0;
			}
			if (p_grdTab_mTab.getValue("ST_RETAILER") != null) {
				st_retailer = Double.parseDouble(p_grdTab_mTab.getValue(
						"ST_RETAILER").toString());
			} else {
				st_retailer = 0;
			}
			if (p_grdTab_mTab.getValue("IT_STEALMELTERS") != null) {
				it_stealmelters = Double.parseDouble(p_grdTab_mTab.getValue(
						"IT_STEALMELTERS").toString());
			} else {
				it_stealmelters = 0;
			}

			if (p_grdTab_mTab.getValue("DSSUR") != null) {
				dbl_dssur = Double.parseDouble(p_grdTab_mTab.getValue("DSSUR")
						.toString());
			} else {
				dbl_dssur = 0;
			}

			if (p_grdTab_mTab.getValue("UOFSUR") != null) {
				dbl_uofsur = Double.parseDouble(p_grdTab_mTab
						.getValue("UOFSUR").toString());
			} else {
				dbl_uofsur = 0;
			}
			// ...................................
			// ....... Ending By Abdul Qayyum.....
			// ...................................

			// adding by AQ 7/2/2015

			if (p_grdTab_mTab.getValue("FCSUR") != null) {
				dbl_fcsur = Double.parseDouble(p_grdTab_mTab.getValue("FCSUR")
						.toString());
			} else {
				dbl_fcsur = 0;
			}

			if (p_grdTab_mTab.getValue("TRSUR") != null) {
				dbl_trsur = Double.parseDouble(p_grdTab_mTab.getValue("TRSUR")
						.toString());
			} else {
				dbl_trsur = 0;
			}

			// ending here by AQ .......

			if (p_grdTab_mTab.getValue("FIXED_ADJ") != null) {
				fixed = Double.parseDouble(p_grdTab_mTab.getValue("FIXED_ADJ")
						.toString());
			} else {
				fixed = 0;
			}

			if (p_grdTab_mTab.getValue("AGR_TARIFF_SUBSIDY") != null) {
				dbl_AgrTrf_subsidy = Double.parseDouble(p_grdTab_mTab.getValue(
						"AGR_TARIFF_SUBSIDY").toString());
			} else {
				dbl_AgrTrf_subsidy = 0;
			}

			if (p_grdTab_mTab.getValue("AGR_FIXCHARGE_SUBSIDY") != null) {
				dbl_AgrFix_subsidy = Double.parseDouble(p_grdTab_mTab.getValue(
						"AGR_FIXCHARGE_SUBSIDY").toString());
			} else {
				dbl_AgrFix_subsidy = 0;
			}

			if (p_grdTab_mTab.getValue("AGR_GST_SUBSIDY") != null) {
				dbl_AgrGST_subsidy = Double.parseDouble(p_grdTab_mTab.getValue(
						"AGR_GST_SUBSIDY").toString());
			} else {
				dbl_AgrGST_subsidy = 0;
			}
			// adding here ........

			if (p_grdTab_mTab.getValue("ZRIR_VAR") != null) {
				dbl_ZRIR_VAR = Double.parseDouble(p_grdTab_mTab.getValue(
						"ZRIR_VAR").toString());
			} else {
				dbl_ZRIR_VAR = 0;
			}

			if (p_grdTab_mTab.getValue("ZRIR_FIX") != null) {
				dbl_ZRIR_FIX = Double.parseDouble(p_grdTab_mTab.getValue(
						"ZRIR_FIX").toString());
			} else {
				dbl_ZRIR_FIX = 0;
			}

			if (p_grdTab_mTab.getValue("ZRIR_NJS") != null) {
				dbl_ZRIR_NJS = Double.parseDouble(p_grdTab_mTab.getValue(
						"ZRIR_NJS").toString());
			} else {
				dbl_ZRIR_NJS = 0;
			}

			if (p_grdTab_mTab.getValue("ZRIR_SEASIONAL") != null) {
				dbl_ZRIR_SEASIONAL = Double.parseDouble(p_grdTab_mTab.getValue(
						"ZRIR_SEASIONAL").toString());
			} else {
				dbl_ZRIR_SEASIONAL = 0;
			}

			if (p_grdTab_mTab.getValue("ZRIR_FC") != null) {
				dbl_ZRIR_FC = Double.parseDouble(p_grdTab_mTab.getValue(
						"ZRIR_FC").toString());
			} else {
				dbl_ZRIR_FC = 0;
			}

			if (p_grdTab_mTab.getValue("REBATE") != null) {
				dbl_REBATE = Double.parseDouble(p_grdTab_mTab
						.getValue("REBATE").toString());
			} else {
				dbl_REBATE = 0;
			}

			// ending here dbl_REBATE

			if (p_grdTab_mTab.getValue("AQTA") != null) {
				dbl_aqta = Double.parseDouble(p_grdTab_mTab.getValue("AQTA")
						.toString());
			} else {
				dbl_aqta = 0;
			}

			if (p_grdTab_mTab.getValue("AQTA2") != null) {
				dbl_aqta2 = Double.parseDouble(p_grdTab_mTab.getValue("AQTA2")
						.toString());
			} else {
				dbl_aqta2 = 0;
			}
			if (p_grdTab_mTab.getValue("AQTA3") != null) {
				dbl_aqta3 = Double.parseDouble(p_grdTab_mTab.getValue("AQTA3")
						.toString());
			} else {
				dbl_aqta3 = 0;
			}
			
			
			if (p_grdTab_mTab.getValue("AQTA4") != null) {
				dbl_aqta4 = Double.parseDouble(p_grdTab_mTab.getValue("AQTA4")
						.toString());
			} else {
				dbl_aqta4 = 0;
			}
			
			if (p_grdTab_mTab.getValue("AQTA5") != null) {
				dbl_aqta5 = Double.parseDouble(p_grdTab_mTab.getValue("AQTA5")
						.toString());
			} else {
				dbl_aqta5 = 0;
			}
			
			if (p_grdTab_mTab.getValue("AQTA7") != null) {
				dbl_aqta7 = Double.parseDouble(p_grdTab_mTab.getValue("AQTA7")
						.toString());
			} else {
				dbl_aqta7 = 0;
			}
			

			if (p_grdTab_mTab.getValue("ADMC") != null) {
				dbl_admc = Double.parseDouble(p_grdTab_mTab.getValue("ADMC")
						.toString());
			} else {
				dbl_admc = 0;
			}

			if (p_grdTab_mTab.getValue("UPSP") != null) {
				dbl_upsp = Double.parseDouble(p_grdTab_mTab.getValue("UPSP")
						.toString());
			} else {
				dbl_upsp = 0;
			}
			
			///  
			if (p_grdTab_mTab.getValue("ZRIR_AQTA1") != null) {
				dbl_ZRIR_AQTA1 = Double.parseDouble(p_grdTab_mTab.getValue("ZRIR_AQTA1")
						.toString());
			} else {
				dbl_ZRIR_AQTA1 = 0;
			}
			
			
			if (p_grdTab_mTab.getValue("ZRIR_AQTA2") != null) {
				dbl_ZRIR_AQTA2 = Double.parseDouble(p_grdTab_mTab.getValue("ZRIR_AQTA2")
						.toString());
			} else {
				dbl_ZRIR_AQTA2 = 0;
			}
			
			if (p_grdTab_mTab.getValue("ZRIR_AQTA3") != null) {
				dbl_ZRIR_AQTA3 = Double.parseDouble(p_grdTab_mTab.getValue("ZRIR_AQTA3")
						.toString());
			} else {
				dbl_ZRIR_AQTA3 = 0;
			}
			
			if (p_grdTab_mTab.getValue("ZRIR_AQTA4") != null) {
				dbl_ZRIR_AQTA4 = Double.parseDouble(p_grdTab_mTab.getValue("ZRIR_AQTA4")
						.toString());
			} else {
				dbl_ZRIR_AQTA4 = 0;
			}
			if (p_grdTab_mTab.getValue("ZRIR_AQTA5") != null) {
				dbl_ZRIR_AQTA5 = Double.parseDouble(p_grdTab_mTab.getValue("ZRIR_AQTA5")
						.toString());
			} else {
				dbl_ZRIR_AQTA5 = 0;
			}
			if (p_grdTab_mTab.getValue("ZRIR_AQTA7") != null) {
				dbl_ZRIR_AQTA7 = Double.parseDouble(p_grdTab_mTab.getValue("ZRIR_AQTA7")
						.toString());
			} else {
				dbl_ZRIR_AQTA7 = 0;
			}
			
			//  --- new comp
			if (p_grdTab_mTab.getValue("ISP2_TARIFF_DIFF") != null) {
				dbl_ISP2_TARIFF_DIFF = Double.parseDouble(p_grdTab_mTab.getValue("ISP2_TARIFF_DIFF")
						.toString());
			} else {
				dbl_ISP2_TARIFF_DIFF = 0;
			}
			if (p_grdTab_mTab.getValue("ISP2_RELIEF") != null) {
				dbl_ISP2_RELIEF = Double.parseDouble(p_grdTab_mTab.getValue("ISP2_RELIEF")
						.toString());
			} else {
				dbl_ISP2_RELIEF = 0;
			}
			
			if (p_grdTab_mTab.getValue("PMREL22") != null) {
				dbl_PMREL22  = Double.parseDouble(p_grdTab_mTab.getValue("PMREL22")
						.toString());
			} else {
				dbl_PMREL22 = 0;
			}
			
			if (p_grdTab_mTab.getValue("WDI25_VAR") != null) {
				dbl_WDI25_VAR  = Double.parseDouble(p_grdTab_mTab.getValue("WDI25_VAR")
						.toString());
			} else {
				dbl_WDI25_VAR = 0;
			}
			if (p_grdTab_mTab.getValue("WDI25_FCSUR") != null) {
				dbl_WDI25_FCSUR  = Double.parseDouble(p_grdTab_mTab.getValue("WDI25_FCSUR")
						.toString());
			} else {
				dbl_WDI25_FCSUR = 0;
			}
			
			if (p_grdTab_mTab.getValue("WDI25_AQTA") != null) {
				dbl_WDI25_AQTA  = Double.parseDouble(p_grdTab_mTab.getValue("WDI25_AQTA")
						.toString());
			} else {
				dbl_WDI25_AQTA = 0;
			}
			
			
			
			
			
			if (p_grdTab_mTab.getValue("UMPL_AQTA") != null) {
				dbl_UMPL_AQTA = Double.parseDouble(p_grdTab_mTab.getValue("UMPL_AQTA")
						.toString());
			} else {
				dbl_UMPL_AQTA = 0;
			}
			
			if (p_grdTab_mTab.getValue("UMPL_AQTA7") != null) {
				dbl_UMPL_AQTA7= Double.parseDouble(p_grdTab_mTab.getValue("UMPL_AQTA7")
						.toString());
			} else {
				dbl_UMPL_AQTA7 = 0;
			}
			
			if (p_grdTab_mTab.getValue("UMPL_VAR") != null) {
				dbl_UMPL_VAR = Double.parseDouble(p_grdTab_mTab.getValue("UMPL_VAR")
						.toString());
			} else {
				dbl_UMPL_VAR = 0;
			}
			
			
			
			
			
			if (p_grdTab_mTab.getValue("ISP2_DISCOUNT") != null) {
				dbl_ISP2_DISCOUNT = Double.parseDouble(p_grdTab_mTab.getValue("ISP2_DISCOUNT")
						.toString());
			} else {
				dbl_ISP2_DISCOUNT = 0;
			}
			if (p_grdTab_mTab.getValue("ISP2_AQTA3") != null) {
				dbl_ISP2_AQTA3 = Double.parseDouble(p_grdTab_mTab.getValue("ISP2_AQTA3")
						.toString());
			} else {
				dbl_ISP2_AQTA3 = 0;
			}
			if (p_grdTab_mTab.getValue("ISP2_AQTA4") != null) {
				dbl_ISP2_AQTA4 = Double.parseDouble(p_grdTab_mTab.getValue("ISP2_AQTA4")
						.toString());
			} else {
				dbl_ISP2_AQTA4 = 0;
			}
			if (p_grdTab_mTab.getValue("ISP2_AQTA5") != null) {
				dbl_ISP2_AQTA5 = Double.parseDouble(p_grdTab_mTab.getValue("ISP2_AQTA5")
						.toString());
			} else {
				dbl_ISP2_AQTA5 = 0;
			}
			if (p_grdTab_mTab.getValue("ISP2_AQTA7") != null) {
				dbl_ISP2_AQTA7 = Double.parseDouble(p_grdTab_mTab.getValue("ISP2_AQTA7")
						.toString());
			} else {
				dbl_ISP2_AQTA7 = 0;
			}
			
		//  --- new comp end here
			
			
			if (p_grdTab_mTab.getValue("ZRIR_ADMC") != null) {
				dbl_ZRIR_ADMC = Double.parseDouble(p_grdTab_mTab.getValue("ZRIR_ADMC")
						.toString());
			} else {
				dbl_ZRIR_ADMC = 0;
			}
			
			String str_CATEGORY_LIST = "";
			
			if (p_grdTab_mTab.getValue("CATEGORY_LIST") != null) {
				str_CATEGORY_LIST = p_grdTab_mTab.getValue("CATEGORY_LIST").toString();
			} else {
				str_CATEGORY_LIST = "";
			}
			


			
			
			

			
			if (p_grdTab_mTab.getValue("CU_NAMECONTACTS_DETAIL_ID") != null) {
				  int_rec_id =  Integer.parseInt(p_grdTab_mTab.getValue("CU_NAMECONTACTS_DETAIL_ID").toString());
				}
				else {
					int_rec_id = 0;
				}
			
			if (str_CATEGORY_LIST.equals("B") || str_CATEGORY_LIST.equals("W")){ 
				gst = 0 ;				
				double total = electrictyDuty + virableCharges + fixedCharges + serviceRent +
				        meterRent + lpfPanelty + dbl_dssur + dbl_fcsur+
				        dbl_UMPL_AQTA7+dbl_UMPL_AQTA+dbl_UMPL_VAR+dbl_aqta + dbl_aqta2+dbl_aqta3+dbl_aqta4+
						dbl_aqta5+dbl_aqta7+dbl_admc;
				String str_fnc = "SELECT FNC_GET_GST_4CP52_V2(" + int_rec_id +  " , "+total+") AS gst_value FROM DUAL";
				doc_userData.setQuery(str_fnc) ;				
				gst = Integer.parseInt(doc_userData.executeQuery(1));
				p_grdTab_mTab.setValue("GST_ADJ", (double)gst);
				
			}
			
			total_adj = salesTax + gst + electrictyDuty + NJSurcharge
					+ meterRent + serviceRent + virableCharges + fixedCharges
					+ lpfPanelty + seasonalCharges + WHITax + EITTax + FTax
					+ lpSurcharge + EQ_Sur + adv_it + st_retailer
					+ it_stealmelters + dbl_dssur + dbl_uofsur + dbl_fcsur
					+ dbl_trsur + additional_sales_tax + dbl_aqta + dbl_aqta2+dbl_aqta3+dbl_aqta4+
					dbl_aqta5+dbl_aqta7
					+ dbl_admc
					+dbl_UMPL_VAR+dbl_UMPL_AQTA+dbl_UMPL_AQTA7;

			// +dbl_ZRIR_FIX+dbl_ZRIR_NJS+dbl_ZRIR_SEASIONAL+dbl_ZRIR_FC; //
			// Remove from addition instrction by Asif iqbal and javed iqban
			// saab 2019-02-21
			System.out.println("total_adj *****   " + total_adj);
//			System.out.println("total_adj   " + total_adj);
			p_grdTab_mTab.setValue("TOTAL_ADJUSTMENT", (double) total_adj);
			// p_grdTab_mTab.setValue("TOTAL_ADJUSTMENT",p_grdTab_mTab.getValue("TOTAL_ADJUSTMENT")==null?0:Double.parseDouble(p_grdTab_mTab.getValue("TOTAL_ADJUSTMENT").toString())+((double)adjestedvalue));

			// subsidyTotal= variable+fixed;
			
			System.out.println("subsidyTotal = "+subsidyTotal);
			
			System.out.println("dbl_WDI25_VAR = "+dbl_WDI25_VAR);
			System.out.println("dbl_WDI25_FCSUR = "+dbl_WDI25_FCSUR);
			System.out.println("dbl_WDI25_AQTA = "+dbl_WDI25_AQTA);
			System.out.println("total sub = "+dbl_WDI25_VAR+dbl_WDI25_FCSUR+dbl_WDI25_AQTA);

			subsidyTotal = dbl_ZRIR_VAR + dbl_ZRIR_FIX + dbl_ZRIR_NJS
					+ dbl_ZRIR_SEASIONAL + dbl_ZRIR_FC + dbl_AgrTrf_subsidy
					+ dbl_AgrFix_subsidy + dbl_AgrGST_subsidy + dbl_REBATE
					+ gstSubsidy+ dbl_upsp+dbl_ZRIR_AQTA1+dbl_ZRIR_AQTA2+dbl_ZRIR_AQTA3+dbl_ZRIR_AQTA4+dbl_ZRIR_AQTA5+dbl_ZRIR_AQTA7+dbl_ZRIR_ADMC+
					dbl_ISP2_TARIFF_DIFF +dbl_ISP2_RELIEF+dbl_ISP2_DISCOUNT+dbl_ISP2_AQTA3+dbl_ISP2_AQTA4+dbl_ISP2_AQTA5+
					dbl_ISP2_AQTA7+dbl_PMREL22  +
					dbl_WDI25_VAR+dbl_WDI25_FCSUR+dbl_WDI25_AQTA
					; 
//					+dbl_UMPL_VAR+dbl_UMPL_AQTA
					;

			p_grdTab_mTab.setValue("EMPTY", (double) subsidyTotal);

		} catch (Exception e) {
			e.printStackTrace();
			return "";
		}
		// GridTabUtil.refreshTab(p_grdTab_mTab, 6);
		return "";
	}// end of method

	// ################################################################################//
	// ///////////************* Amount_WE Callout *************//////////
	// ###############################################################################//

	public String pbl_str_amount_WE(Properties p_ctx, int p_int_WindowNo,
			GridTab p_grdTab_mTab, GridField p_grdFld_mField, Object p_obj_value) {
		System.out.println("@{}{}{}{}{}}{} Total Amount_WE call out :"
				+ p_obj_value);
		try {
			int int_rec_id = 0 ;
			double total_amount = 0;
			double gst = 0;
			double dbl_we_AQTA = 0;
			double dbl_we_AQTA2 = 0;
			double dbl_we_AQTA3 = 0;
			double dbl_we_AQTA4 = 0;
			double dbl_we_AQTA5 = 0;
			double dbl_we_AQTA7 = 0;
			double dbl_we_ADMC = 0;
			double NJSurcharge = 0;
			double virableCharges = 0;
			double adv_it = 0;

			double dssur_credit = 0;
			double uofsur_credit = 0;

			double FCsur_credit = 0;
			double TRsur_credit = 0;

			if (p_grdTab_mTab.getValue("GST") != null) {
				gst = Double.parseDouble(p_grdTab_mTab.getValue("GST")
						.toString());
			} else {
				gst = 0;
			}
			// ............AQ.......................
			if (p_grdTab_mTab.getValue("ADV_IT") != null) {
				adv_it = Double.parseDouble(p_grdTab_mTab.getValue("ADV_IT")
						.toString());
			} else {
				adv_it = 0;
			}

			if (p_grdTab_mTab.getValue("DSSUR_CREDIT") != null) {
				dssur_credit = Double.parseDouble(p_grdTab_mTab.getValue(
						"DSSUR_CREDIT").toString());
			} else {
				dssur_credit = 0;
			}

			if (p_grdTab_mTab.getValue("UOFSUR_CREDIT") != null) {
				uofsur_credit = Double.parseDouble(p_grdTab_mTab.getValue(
						"UOFSUR_CREDIT").toString());
			} else {
				uofsur_credit = 0;
			}

			if (p_grdTab_mTab.getValue("FCSUR_CREDIT") != null) {
				FCsur_credit = Double.parseDouble(p_grdTab_mTab.getValue(
						"FCSUR_CREDIT").toString());
			} else {
				FCsur_credit = 0;
			}

			if (p_grdTab_mTab.getValue("TRSUR_CREDIT") != null) {
				TRsur_credit = Double.parseDouble(p_grdTab_mTab.getValue(
						"TRSUR_CREDIT").toString());
			} else {
				TRsur_credit = 0;
			}

			// ..........end here aq.......................
			if (p_grdTab_mTab.getValue("NJS") != null) {
				NJSurcharge = Double.parseDouble(p_grdTab_mTab.getValue("NJS")
						.toString());
			} else {
				NJSurcharge = 0;
			}
			if (p_grdTab_mTab.getValue("VAIABLE_CHARGES") != null) {
				virableCharges = Double.parseDouble(p_grdTab_mTab.getValue(
						"VAIABLE_CHARGES").toString());
			} else {
				virableCharges = 0;
			}

			// Adding aqta by Najib Ullah In we
			if (p_grdTab_mTab.getValue("WE_AQTA") != null) {
				dbl_we_AQTA = Double.parseDouble(p_grdTab_mTab.getValue(
						"WE_AQTA").toString());
				System.out.println("WE_AQTA is   " + dbl_we_AQTA);
			} else {
				dbl_we_AQTA = 0;
			}

			if (p_grdTab_mTab.getValue("WE_AQTA2") != null) {
				dbl_we_AQTA2 = Double.parseDouble(p_grdTab_mTab.getValue(
						"WE_AQTA2").toString());
				System.out.println("WE_AQTA2 is   " + dbl_we_AQTA2);
			} else {
				dbl_we_AQTA2 = 0;
			}
			if (p_grdTab_mTab.getValue("WE_AQTA3") != null) {
				dbl_we_AQTA3 = Double.parseDouble(p_grdTab_mTab.getValue(
						"WE_AQTA3").toString());
				System.out.println("WE_AQTA3 is   " + dbl_we_AQTA3);
			} else {
				dbl_we_AQTA3 = 0;
			}
			
			if (p_grdTab_mTab.getValue("WE_AQTA4") != null) {
				dbl_we_AQTA4 = Double.parseDouble(p_grdTab_mTab.getValue(
						"WE_AQTA4").toString());
				System.out.println("WE_AQTA4 is   " + dbl_we_AQTA4);
			} else {
				dbl_we_AQTA4 = 0;
			}
			
			if (p_grdTab_mTab.getValue("WE_AQTA5") != null) {
				dbl_we_AQTA5 = Double.parseDouble(p_grdTab_mTab.getValue(
						"WE_AQTA5").toString());
				System.out.println("WE_AQTA5 is   " + dbl_we_AQTA5);
			} else {
				dbl_we_AQTA5 = 0;
			}
			if (p_grdTab_mTab.getValue("WE_AQTA7") != null) {
				dbl_we_AQTA7= Double.parseDouble(p_grdTab_mTab.getValue(
						"WE_AQTA7").toString());
				System.out.println("WE_AQTA7 is   " + dbl_we_AQTA7);
			} else {
				dbl_we_AQTA7 = 0;
			}
			
			
			
			if (p_grdTab_mTab.getValue("WE_ADMC") != null) {
				dbl_we_ADMC = Double.parseDouble(p_grdTab_mTab.getValue(
						"WE_ADMC").toString());
				System.out.println("WE_ADMC is   " + dbl_we_ADMC);
			} else {
				dbl_we_ADMC = 0;
			}
			
			

			String str_CATEGORY_LIST = "";
			
			if (p_grdTab_mTab.getValue("CATEGORY_LIST") != null) {
				str_CATEGORY_LIST = p_grdTab_mTab.getValue("CATEGORY_LIST").toString();
			} else {
				str_CATEGORY_LIST = "";
			}
			
			if (p_grdTab_mTab.getValue("CU_NAMECONTACTS_DETAIL_ID") != null) {
				  int_rec_id =  Integer.parseInt(p_grdTab_mTab.getValue("CU_NAMECONTACTS_DETAIL_ID").toString());
				}
				else {
					int_rec_id = 0;
				}
			
//			if ( str_CATEGORY_LIST.equals("W")){ 
				gst = 0 ;				
				double total =   virableCharges  +
				          dssur_credit + FCsur_credit+
				        dbl_we_AQTA + dbl_we_AQTA2 + dbl_we_ADMC+dbl_we_AQTA3+dbl_we_AQTA4+dbl_we_AQTA5+dbl_we_AQTA7+dbl_we_ADMC;
				String str_fnc = "SELECT FNC_GET_GST_4CP52_V2(" + int_rec_id +  " , "+total+") AS gst_value FROM DUAL";
				doc_userData.setQuery(str_fnc) ;				
				gst = Integer.parseInt(doc_userData.executeQuery(1));
				p_grdTab_mTab.setValue("GST", (double)gst);
				
//			}
						
			total_amount = gst + NJSurcharge + virableCharges + adv_it
					+ dssur_credit + uofsur_credit + FCsur_credit
					+ TRsur_credit + dbl_we_AQTA + dbl_we_AQTA2 + dbl_we_ADMC+dbl_we_AQTA3+dbl_we_AQTA4+dbl_we_AQTA5+dbl_we_AQTA7;
			p_grdTab_mTab.setValue("TOTAL_AMOUNT", (double) total_amount);

		} catch (Exception e) {
			e.printStackTrace();
			return "";
		}
		return "";
	}// end of method

	// ################################################################################//
	// ///////////************* Subsidies Amount Adjusted Callout
	// *************//////////
	// ###############################################################################//

	public String pbl_str_SubsidiesAmountAdjusted(Properties p_ctx,
			int p_int_WindowNo, GridTab p_grdTab_mTab,
			GridField p_grdFld_mField, Object p_obj_value) {
		System.out.println("@{}{}{}{}{}}{} Total Units Adjusted call out :"
				+ p_obj_value);
		if (p_obj_value == null) {
			return "";

		}// end if
		try {

			double adjestedvalue = Double.parseDouble(p_obj_value.toString());

			p_grdTab_mTab.setValue("EMPTY", (double) adjestedvalue);

		} catch (Exception e) {
			e.printStackTrace();
			return "";
		}
		// GridTabUtil.refreshTab(p_grdTab_mTab, 6);
		return "";
	}// end of method

	// ################################################################################//
	// ///////////**************** Save Value Callout
	// ****************/////////////
	// ###############################################################################//
//	public String pbl_str_saveValue_rev(Properties p_ctx, int p_int_WindowNo,
	public String pbl_str_saveValue(Properties p_ctx, int p_int_WindowNo,
			GridTab p_grdTab_mTab, GridField p_grdFld_mField, Object p_obj_value) {
		System.out.println("@{}{}{}{}{}}{} Billing Month Callout :"
				+ p_obj_value);
		if (p_obj_value == null || p_obj_value.toString().equals("0")) {
			return "";

		}// end if
		try {
			System.out.println("p_obj_value:  " + p_obj_value.toString());
			int header_id = Integer.parseInt(p_grdTab_mTab.getValue(
					"CU_NAMECONTACTS_DETAIL_ID").toString());
			System.out.println("header_id:  " + header_id);

			p_grdTab_mTab.dataSave(false);

			int BillingMonth = Integer.parseInt(p_grdTab_mTab.getValue(
					"BILLING_MONTH").toString());
			System.out.println("BillingMonth:  " + BillingMonth);
			
//			int NoOfMonth = Integer.parseInt(p_grdTab_mTab.getValue(
//					"NOOFMONTHS").toString());
//			System.out.println("NOOFMONTHS:  " + NoOfMonth);

			String str_category = "" , str_customer_id = "";
			Statement stm = DB.createStatement();
			String query = "", str_custQuery = "";
			query = "select CATEGORY_LIST from CP_CATEGORY where CU_NAMECONTACTS_DETAIL_ID = "
					+ header_id + "";
			System.out.println("Query  :" + query);
			ResultSet rs = stm.executeQuery(query);
			System.out.println("Query executed :" + query);

			if (rs.next()) {
				str_category = rs.getString(1);
				System.out.println("@@@@@@@@@@@@ str_category = "
						+ str_category);
			}
			
//			str_custQuery =	"select CUSTOMERID  From cu_namecontacts_detail where CU_NAMECONTACTS_DETAIL_ID = "+header_id;
//			
//			ResultSet rs1 = stm.executeQuery(query);
//			System.out.println("Query executed :" + query);
//
//			if (rs1.next()) {
//				str_customer_id = rs1.getString(1);
//				System.out.println("@@@@@@@@@@@@ str_customer_id = "
//						+ str_customer_id);
//			}
			
			if (str_category.equalsIgnoreCase("F") && BillingMonth <= 23) {
				query = "update CP_CATEGORY set FLAG_RO = 1 where CU_NAMECONTACTS_DETAIL_ID="
						+ header_id + "";
				System.out.println("Query By AQ ...." + query);
				stm.executeUpdate(query);
				// GridTabUtil.refreshTab(p_grdTab_mTab, 3);
				p_grdTab_mTab.dataSave(true);

				// ----------------------------
				int flag = 1;
				p_grdTab_mTab.setValue("FLAG", (double) flag);
				p_grdTab_mTab.setValue("CALCULATE_ADJUSTMENTS", 'N');
				GridTabUtil.refreshTab(p_grdTab_mTab, 6);
				System.out.println("@@@@@@@@@@@@@@@@ flag_Ro==============1:");
			} else {
				query = "update CP_CATEGORY set FLAG_RO = 0 where CU_NAMECONTACTS_DETAIL_ID="
						+ header_id + "";
				System.out.println("Query By AQ ...." + query);
				stm.executeUpdate(query);
				// GridTabUtil.refreshTab(p_grdTab_mTab, 3);
				p_grdTab_mTab.dataSave(true);
				// ----------------------------
				int flag = 0;
				p_grdTab_mTab.setValue("FLAG", (double) flag);
				p_grdTab_mTab.setValue("CALCULATE_ADJUSTMENTS", 'Y');
				GridTabUtil.refreshTab(p_grdTab_mTab, 6);
				System.out.println("@@@@@@@@@@@@@@@@ flag_Ro==============0:");
			}
		} catch (Exception e) {
			e.printStackTrace();
			return "";
		}
		return "";
	}// end of method

	
	public String pbl_str_saveValue_old_forAutoReading_workingwasdeployedButRollback(Properties p_ctx, int p_int_WindowNo,
//	public String pbl_str_saveValue(Properties p_ctx, int p_int_WindowNo,
			GridTab p_grdTab_mTab, GridField p_grdFld_mField, Object p_obj_value) {
		System.out.println("@{}{}{}{}{}}{} Billing Month Callout :-"
				+ p_obj_value);
		if (p_obj_value == null || p_obj_value.toString().equals("0")) {
			return "";

		}// end if
		try {
			System.out.println("p_obj_value:  " + p_obj_value.toString());
			int header_id = Integer.parseInt(p_grdTab_mTab.getValue(
					"CU_NAMECONTACTS_DETAIL_ID").toString());
			System.out.println("header_id::  " + header_id);

			p_grdTab_mTab.dataSave(false);

			int BillingMonth = Integer.parseInt(p_grdTab_mTab.getValue(
					"BILLING_MONTH").toString());
			System.out.println("BillingMonth:  " + BillingMonth);
			int NoOfMonth = 0 ;
			try{
			 NoOfMonth = Integer.parseInt(p_grdTab_mTab.getValue(
					"NOOFMONTHS").toString());
			}catch(NullPointerException e) {
				NoOfMonth = 0 ;
				System.out.println("NullPointerException thrown!");
			}
			System.out.println("NOOFMONTHS:  " + NoOfMonth);


			String str_category = "" , str_customer_id = "";
			Statement stm = DB.createStatement();
			String query = "", str_custQuery = "";
			query = "select CATEGORY_LIST from CP_CATEGORY where CU_NAMECONTACTS_DETAIL_ID = "
					+ header_id + "";
			System.out.println("Query  :" + query);
			ResultSet rs = stm.executeQuery(query);
			System.out.println("Query executed :" + query);

			if (rs.next()) {
				str_category = rs.getString(1);
				System.out.println("@@@@@@@@@@@@ str_category = "
						+ str_category);
			}
			
			str_custQuery =	"select CUSTOMERID  From cu_namecontacts_detail where CU_NAMECONTACTS_DETAIL_ID = "+header_id;
			
			ResultSet rs1 = stm.executeQuery(str_custQuery);
			System.out.println("Query executed :" + str_custQuery);

			if (rs1.next()) {
				str_customer_id = rs1.getString(1);
				System.out.println("@@@@@@@@@@@@ str_customer_id = "
						+ str_customer_id);
			}
			String str_deleteFrom = " delete from CP_TOTALUNITS_CHARGED where  CU_NAMECONTACTS_DETAIL_ID = "+header_id;
			doc_userData.setQuery(str_deleteFrom) ;
			doc_userData.executeQuery ();
		if(str_category.equalsIgnoreCase("A")) {
			for ( int i =  0 ; i< NoOfMonth  ; i++){
			 int 	LoopBillingMonth = BillingMonth-i;
//				PblDocument doc_userData = new PblDocument();
			String str_unitCharged =	" select   \n"+ 
				         "  nvl(sum(case when umrmd_setno = 1 and umrmd_metercategory = 1 then umrmd_unitstobebilled end) ,0) offpeak_kwh , \n"+ 
				         "  nvl(sum(case when umrmd_setno = 2 and umrmd_metercategory = 1 then umrmd_unitstobebilled end) ,0) peak_kwh , \n"+ 
				         "  nvl(sum(case when umrmd_setno = 1 and umrmd_metercategory = 1 then umrmd_unitstobebilled end) ,0) + \n"+ 
				         "  nvl(sum(case when umrmd_setno = 2 and umrmd_metercategory = 1 then umrmd_unitstobebilled end) ,0) total_kwh , \n"+
				         "  nvl(sum(case when umrmd_setno = 1 and umrmd_metercategory = 2 then umrmd_unitstobebilled end) ,0) offpeak_kvarh , \n"+ 
				         "  nvl(sum(case when umrmd_setno = 2 and umrmd_metercategory = 2 then umrmd_unitstobebilled end) ,0) peak_kvarh , \n"+ 
				         "  nvl(sum(case when umrmd_setno = 1 and umrmd_metercategory = 3 then umrmd_unitstobebilled end) ,0) offpeak_mdi , \n"+ 
				         "  nvl(sum(case when umrmd_setno = 2 and umrmd_metercategory = 3 then umrmd_unitstobebilled end) ,0) peak_mdi , \n"+ 
				         "  nvl(sum(case when umrmd_setno = 3 and umrmd_metercategory = 1 then umrmd_unitstobebilled end) ,0) offpeak_kwh_export , \n"+ 
				         "  nvl(sum(case when umrmd_setno = 4 and umrmd_metercategory = 1 then umrmd_unitstobebilled end) ,0) peak_kwh_export , \n"+

						 "  nvl(sum(case when umrmd_setno = 3 and umrmd_metercategory = 1 then umrmd_unitstobebilled end) ,0) + \n"+ 
						 "  nvl(sum(case when umrmd_setno = 4 and umrmd_metercategory = 1 then umrmd_unitstobebilled end) ,0) total_kwh_export , \n"+ 
				         
				         "  nvl(sum(case when umrmd_setno = 3 and umrmd_metercategory = 2 then umrmd_unitstobebilled end) ,0) offpeak_kvarh_export , \n"+ 
				         "  nvl(sum(case when umrmd_setno = 4 and umrmd_metercategory = 2 then umrmd_unitstobebilled end) ,0) peak_kvarh_export , \n"+ 
				         "  nvl(sum(case when umrmd_setno = 3 and umrmd_metercategory = 3 then umrmd_unitstobebilled end) ,0) offpeak_mdi_export , \n"+ 
				         "  nvl(sum(case when umrmd_setno = 4 and umrmd_metercategory = 3 then umrmd_unitstobebilled end) ,0) peak_mdi_export , umrd_cust_id_Ref \n"+ 
				    "  from tbl_doc_index \n"+ 
				    "  inner join LESCOPROD.TBL_MRDETAIL on umrd_doc_id_Ref = doc_id and TBL_DOC_INDEX.DOC_CURRENTVERSION = umrd_version  \n"+ 
				    "  inner join LESCOPROD.TBL_MRMETERDETAIL on umrmd_umrd_id_Ref = umrd_Id  \n"+ 
				    "  where umrd_cust_id_Ref = "+str_customer_id+" and doc_billcyc_id_Ref = "+LoopBillingMonth+" and doc_docs_id_Ref = 6 and doc_doct_id_Ref in (4,5,6) \n"+ 
				    "  group by umrd_cust_id_Ref " ;
			
			doc_userData.addNewTable("UNITSHISTORY",str_unitCharged) ;
			int	int_offPeakKwh    = 0 ,int_PeakKwh = 0 ,int_offPeakKvarh =0 , int_PeakKvarh = 0 ,int_offPeakmdi = 0 ,int_Peakmdi = 0 ,int_KwhTotal = 0 ,
				int_offPeakKwh_export = 0 , int_PeakKwh_export = 0 ,int_KwhTotal_export = 0 ,int_offPeakKvarh_export = 0 ,int_PeakKvarh_export = 0 ,
						int_offPeakmdi_export = 0 ,int_Peakmdi_export = 0 ;
			if (doc_userData.isNextRowAvailable("UNITSHISTORY")){
//				str_categroyList =  p_obj_UserData.pbl_str_getData("CP_CATEGORY","CATEGORY_LIST")   ;
											
				 	int_offPeakKwh    = Integer.parseInt(doc_userData.getData("UNITSHISTORY","offpeak_kwh"))  ;
				 	int_PeakKwh       = Integer.parseInt(doc_userData.getData("UNITSHISTORY","peak_kwh"))  ;
				 	int_offPeakKvarh  = Integer.parseInt(doc_userData.getData("UNITSHISTORY","offpeak_kvarh"))  ;
				  	int_PeakKvarh     = Integer.parseInt(doc_userData.getData("UNITSHISTORY","peak_kvarh"))  ;    
				 	int_offPeakmdi    = Integer.parseInt(doc_userData.getData("UNITSHISTORY","offpeak_mdi"))  ;   
				 	int_Peakmdi       = Integer.parseInt(doc_userData.getData("UNITSHISTORY","peak_mdi"))  ;    
				 	int_KwhTotal      = Integer.parseInt(doc_userData.getData("UNITSHISTORY","total_kwh"))  ;
				 	
				 	int_offPeakKwh_export   = Integer.parseInt(doc_userData.getData("UNITSHISTORY","offpeak_kwh_export"))  ;
					int_PeakKwh_export      = Integer.parseInt(doc_userData.getData("UNITSHISTORY","peak_kwh_export"))  ;
					int_KwhTotal_export     = Integer.parseInt(doc_userData.getData("UNITSHISTORY","total_kwh_export"))  ; 
					int_offPeakKvarh_export = Integer.parseInt(doc_userData.getData("UNITSHISTORY","offpeak_kvarh_export"))  ;  
					int_PeakKvarh_export    = Integer.parseInt(doc_userData.getData("UNITSHISTORY","peak_kvarh_export"))  ;  
					int_offPeakmdi_export   = Integer.parseInt(doc_userData.getData("UNITSHISTORY","offpeak_mdi_export"))  ;   
					int_Peakmdi_export      = Integer.parseInt(doc_userData.getData("UNITSHISTORY","peak_mdi_export"))  ;  
			}
								 		 		 
			String str_adj = "  SELECT  \n"+ 
					 "  CAUH_CUST_ID_REF,  \n"+ 
					 " SUM(NVL(CAUH_KWH_OP,0)) AS CAUH_KWH_OP ,  \n"+ 
					 "  SUM(NVL(CAUH_KWH_P,0)) CAUH_KWH_P ,  \n"+ 
					 "  SUM(NVL(CAUH_KVARH_OP,0)) CAUH_KVARH_OP ,  \n"+ 
					 "  SUM(NVL(CAUH_KVARH_P,0)) CAUH_KVARH_P ,  \n"+ 
					 "  SUM(NVL(CAUH_MDI_OP,0)) CAUH_MDI_OP ,  \n"+ 
					 "  SUM(NVL(CAUH_MDI_P,0)) CAUH_MDI_P  \n"+ 
					 "  FROM   LESCOPROD.TBL_CP52ADJUSTEDUNITSHISTORY  \n"+ 
					 "  WHERE CAUH_CUST_ID_REF = "+str_customer_id+" AND CAUH_BILLCYC_ID_REF = "+LoopBillingMonth+"   \n"+ 
					 "  GROUP BY CAUH_CUST_ID_REF " ;
		  int 	 int_OP_kKwh_adj= 0 ,int_P_Kwh_adj = 0 , int_op_kvarh_adj = 0 , int_p_kvarh_adj = 0 ,int_OP_MDI = 0 ,int_P_MDI = 0 ;
			 doc_userData.addNewTable("ADJHISTORY",str_adj) ;
			 if (doc_userData.isNextRowAvailable("ADJHISTORY")){
			 
				 int_OP_kKwh_adj  = Integer.parseInt(doc_userData.getData("ADJHISTORY","CAUH_KWH_OP"))  ;
				 int_P_Kwh_adj    = Integer.parseInt(doc_userData.getData("ADJHISTORY","CAUH_KWH_P"))  ;
				 int_op_kvarh_adj = Integer.parseInt(doc_userData.getData("ADJHISTORY","CAUH_KVARH_OP"))  ;
				 int_p_kvarh_adj  = Integer.parseInt(doc_userData.getData("ADJHISTORY","CAUH_KVARH_P"))  ;
				 int_OP_MDI       = Integer.parseInt(doc_userData.getData("ADJHISTORY","CAUH_MDI_OP"))  ;
				 int_P_MDI        = Integer.parseInt(doc_userData.getData("ADJHISTORY","CAUH_MDI_P"))  ;
	
			 }
		
		 
		 
		 
	String insertQuery =	 " INSERT INTO CP_TOTALUNITS_CHARGED ( \n"+
		    "  CP_TOTALUNITS_CHARGED_ID, \n"+
		    "  CU_NAMECONTACTS_DETAIL_ID, \n"+
		    "  UNITS_CHARGED_OFFPEAK_KWH, \n"+
		    "  UNITS_CHARGED_PEAK_KWH, \n"+
		    "  UNITS_CHARGED_OFFPEAK_KVARH, \n"+
		    "  UNITS_CHARGED_PEAK_KVARH, \n"+
		    "  UNITS_CHARGED_OFFPEAK_MDI, \n"+		    
		    "  UNITS_CHARGED_PEAK_MDI, \n"+
		    "  READ_ONLY, \n"+
		    "  CONNECTION_TYPE, \n"+
		    "  UNITS_CHARGED, \n"+
		     "ISACTIVE,\n"+
			    "AD_CLIENT_ID,\n"+
			    "AD_ORG_ID,\n"+
			    "CREATED,\n"+
			    "UPDATED,\n"+
			    "CREATEDBY,\n"+
			    "UPDATEDBY,\n"+
            "  UNITS_CHARGED_OFFPEAK_KWHNM, \n"+"  UNITS_CHARGED_PEAK_KWHNM, \n"+ "  UNITS_CHARGEDNM, \n"+"  UNITS_CHARGED_OFFPEAK_KVARHNM, \n"+
		    "  UNITS_CHARGED_PEAK_KVARHNM, \n"+
		    "  UNITS_CHARGED_OFFPEAK_MDINM, \n"+		   
		    "  UNITS_CHARGED_PEAK_MDINM, \n"+
		    
		    "  IS_CTA_ID_REF, \n"+
		  
		    "  BILLING_MONTH , KWH_ADJ_OP , KWH_ADJ_P , KVARH_ADJ_OP , KVARH_ADJ_P , MDI_ADJ_OP , MDI_ADJ_P \n"+
		" ) VALUES (  CP_TOTALUNITS_CHARGED_ID.nextval , "+header_id+" , "+int_offPeakKwh+" , "+int_PeakKwh+" , "+int_offPeakKvarh+" , "+int_PeakKvarh+" , "+int_offPeakmdi+" ," +
				" \n "+int_Peakmdi+" , '', '',"+int_KwhTotal+" ,'Y' , 0 , 0 ,sysdate , sysdate ,0,0, "+int_offPeakKwh_export+" ,"+int_PeakKwh_export+","+int_KwhTotal_export+"," +
						" "+int_offPeakKvarh_export+","+int_PeakKvarh_export+", "+int_offPeakmdi_export+", "+int_Peakmdi_export+",1,"+LoopBillingMonth+" ,\n"+
				        " "+int_OP_kKwh_adj+","+int_P_Kwh_adj+", "+int_op_kvarh_adj+", "+int_p_kvarh_adj+", "+int_OP_MDI+", "+int_P_MDI+" \n"+	    
		"  ) ";
	
		doc_userData.setQuery(insertQuery) ;
		doc_userData.executeQuery ();
	
			}
		}
		else {
			for ( int i =  0 ; i< NoOfMonth  ; i++){
				 int 	LoopBillingMonth = BillingMonth-i;
//					PblDocument doc_userData = new PblDocument();
				String str_unitCharged =	" select   \n"+ 
					         "  nvl(sum(case when umrmd_setno = 1 and umrmd_metercategory = 1 then umrmd_unitstobebilled end) ,0) offpeak_kwh , \n"+ 
					         "  nvl(sum(case when umrmd_setno = 2 and umrmd_metercategory = 1 then umrmd_unitstobebilled end) ,0) peak_kwh , \n"+ 
					         "  nvl(sum(case when umrmd_setno = 1 and umrmd_metercategory = 1 then umrmd_unitstobebilled end) ,0) + \n"+ 
					         "  nvl(sum(case when umrmd_setno = 2 and umrmd_metercategory = 1 then umrmd_unitstobebilled end) ,0) total_kwh , \n"+
					         "  nvl(sum(case when umrmd_setno = 1 and umrmd_metercategory = 2 then umrmd_unitstobebilled end) ,0) offpeak_kvarh , \n"+ 
					         "  nvl(sum(case when umrmd_setno = 2 and umrmd_metercategory = 2 then umrmd_unitstobebilled end) ,0) peak_kvarh , \n"+ 
					         "  nvl(sum(case when umrmd_setno = 1 and umrmd_metercategory = 3 then umrmd_unitstobebilled end) ,0) offpeak_mdi , \n"+ 
					         "  nvl(sum(case when umrmd_setno = 2 and umrmd_metercategory = 3 then umrmd_unitstobebilled end) ,0) peak_mdi , \n"+ 
					         " umrd_cust_id_Ref \n"+ 
					    "  from tbl_doc_index \n"+ 
					    "  inner join LESCOPROD.TBL_MRDETAIL on umrd_doc_id_Ref = doc_id and TBL_DOC_INDEX.DOC_CURRENTVERSION = umrd_version  \n"+ 
					    "  inner join LESCOPROD.TBL_MRMETERDETAIL on umrmd_umrd_id_Ref = umrd_Id  \n"+ 
					    "  where umrd_cust_id_Ref = "+str_customer_id+" and doc_billcyc_id_Ref = "+LoopBillingMonth+" and doc_docs_id_Ref = 6 and doc_doct_id_Ref in (4,5,6) \n"+ 
					    "  group by umrd_cust_id_Ref " ;
//				doc_userData.setQuery(str_unitCharged) ;
				
				doc_userData.addNewTable("UNITSHISTORY",str_unitCharged) ;
				int	int_offPeakKwh    = 0 ,int_PeakKwh = 0 ,int_offPeakKvarh =0 , int_PeakKvarh = 0 ,int_offPeakmdi = 0 ,int_Peakmdi = 0 ,int_KwhTotal = 0 ;
				if (doc_userData.isNextRowAvailable("UNITSHISTORY")){
//					str_categroyList =  p_obj_UserData.pbl_str_getData("CP_CATEGORY","CATEGORY_LIST")   ;
				
					
					
					 	int_offPeakKwh    = Integer.parseInt(doc_userData.getData("UNITSHISTORY","offpeak_kwh"))  ;
					 	int_PeakKwh       = Integer.parseInt(doc_userData.getData("UNITSHISTORY","peak_kwh"))  ;
					 	int_offPeakKvarh  = Integer.parseInt(doc_userData.getData("UNITSHISTORY","offpeak_kvarh"))  ;
					  	int_PeakKvarh     = Integer.parseInt(doc_userData.getData("UNITSHISTORY","peak_kvarh"))  ;    
					 	int_offPeakmdi    = Integer.parseInt(doc_userData.getData("UNITSHISTORY","offpeak_mdi"))  ;   
					 	int_Peakmdi       = Integer.parseInt(doc_userData.getData("UNITSHISTORY","peak_mdi"))  ;    
					 	int_KwhTotal      = Integer.parseInt(doc_userData.getData("UNITSHISTORY","total_kwh"))  ;
				}
			 
			 String str_adj = "  SELECT  \n"+ 
					 "  CAUH_CUST_ID_REF,  \n"+ 
					 " SUM(NVL(CAUH_KWH_OP,0)) AS CAUH_KWH_OP ,  \n"+ 
					 "  SUM(NVL(CAUH_KWH_P,0)) CAUH_KWH_P ,  \n"+ 
					 "  SUM(NVL(CAUH_KVARH_OP,0)) CAUH_KVARH_OP ,  \n"+ 
					 "  SUM(NVL(CAUH_KVARH_P,0)) CAUH_KVARH_P ,  \n"+ 
					 "  SUM(NVL(CAUH_MDI_OP,0)) CAUH_MDI_OP ,  \n"+ 
					 "  SUM(NVL(CAUH_MDI_P,0)) CAUH_MDI_P  \n"+ 
					 "  FROM   LESCOPROD.TBL_CP52ADJUSTEDUNITSHISTORY  \n"+ 
					 "  WHERE CAUH_CUST_ID_REF = "+str_customer_id+" AND CAUH_BILLCYC_ID_REF = "+LoopBillingMonth+"   \n"+ 
					 "  GROUP BY CAUH_CUST_ID_REF " ;
		  int 	 int_OP_kKwh_adj= 0 ,int_P_Kwh_adj = 0 , int_op_kvarh_adj = 0 , int_p_kvarh_adj = 0 ,int_OP_MDI = 0 ,int_P_MDI = 0 ;
			 doc_userData.addNewTable("ADJHISTORY",str_adj) ;
			 if (doc_userData.isNextRowAvailable("ADJHISTORY")){
			 
				 int_OP_kKwh_adj  = Integer.parseInt(doc_userData.getData("ADJHISTORY","CAUH_KWH_OP"))  ;
				 int_P_Kwh_adj    = Integer.parseInt(doc_userData.getData("ADJHISTORY","CAUH_KWH_P"))  ;
				 int_op_kvarh_adj = Integer.parseInt(doc_userData.getData("ADJHISTORY","CAUH_KVARH_OP"))  ;
				 int_p_kvarh_adj  = Integer.parseInt(doc_userData.getData("ADJHISTORY","CAUH_KVARH_P"))  ;
				 int_OP_MDI       = Integer.parseInt(doc_userData.getData("ADJHISTORY","CAUH_MDI_OP"))  ;
				 int_P_MDI        = Integer.parseInt(doc_userData.getData("ADJHISTORY","CAUH_MDI_P"))  ;
	
			 }
			 
			 			 
		String insertQuery =	 " INSERT INTO CP_TOTALUNITS_CHARGED ( \n"+
			    "  CP_TOTALUNITS_CHARGED_ID, \n"+
			    "  CU_NAMECONTACTS_DETAIL_ID, \n"+
			    "  UNITS_CHARGED_OFFPEAK_KWH, \n"+
			    "  UNITS_CHARGED_PEAK_KWH, \n"+
			    "  UNITS_CHARGED_OFFPEAK_KVARH, \n"+
			    "  UNITS_CHARGED_PEAK_KVARH, \n"+
			    "  UNITS_CHARGED_OFFPEAK_MDI, \n"+		    
			    "  UNITS_CHARGED_PEAK_MDI, \n"+
			    "  READ_ONLY, \n"+
			    "  CONNECTION_TYPE, \n"+
			    "  UNITS_CHARGED, \n"+
			     "ISACTIVE,\n"+
				    "AD_CLIENT_ID,\n"+
				    "AD_ORG_ID,\n"+
				    "CREATED,\n"+
				    "UPDATED,\n"+
				    "CREATEDBY,\n"+
				    "UPDATEDBY,\n"+
	            "  UNITS_CHARGED_OFFPEAK_KWHNM, \n"+"  UNITS_CHARGED_PEAK_KWHNM, \n"+ "  UNITS_CHARGEDNM, \n"+"  UNITS_CHARGED_OFFPEAK_KVARHNM, \n"+
			    "  UNITS_CHARGED_PEAK_KVARHNM, \n"+
			    "  UNITS_CHARGED_OFFPEAK_MDINM, \n"+		   
			    "  UNITS_CHARGED_PEAK_MDINM, \n"+
			    
			    "  IS_CTA_ID_REF, \n"+
			  
			    "  BILLING_MONTH , KWH_ADJ_OP , KWH_ADJ_P , KVARH_ADJ_OP , KVARH_ADJ_P , MDI_ADJ_OP , MDI_ADJ_P \n"+
			" ) VALUES (  CP_TOTALUNITS_CHARGED_ID.nextval , "+header_id+" , "+int_offPeakKwh+" , "+int_PeakKwh+" , "+int_offPeakKvarh+" , "+int_PeakKvarh+" , "+int_offPeakmdi+" ," +
					" \n "+int_Peakmdi+" , '', '',"+int_KwhTotal+" ,'Y' , 0 , 0 ,sysdate , sysdate ,0,0, 0 ,0,0," +
							" 0,0, 0, 0,1,"+LoopBillingMonth+" , \n"+
				        " "+int_OP_kKwh_adj+","+int_P_Kwh_adj+", "+int_op_kvarh_adj+", "+int_p_kvarh_adj+", "+int_OP_MDI+", "+int_P_MDI+" \n"+	    
			"  ) ";
		
			doc_userData.setQuery(insertQuery) ;
			doc_userData.executeQuery ();
		
				}
			
			
		}
			
			if (str_category.equalsIgnoreCase("F") && BillingMonth <= 23) {
				query = "update CP_CATEGORY set FLAG_RO = 1 where CU_NAMECONTACTS_DETAIL_ID="
						+ header_id + "";
				System.out.println("Query By AQ ...." + query);
				stm.executeUpdate(query);
				// GridTabUtil.refreshTab(p_grdTab_mTab, 3);
				p_grdTab_mTab.dataSave(true);

				// ----------------------------
				int flag = 1;
				p_grdTab_mTab.setValue("FLAG", (double) flag);
				p_grdTab_mTab.setValue("CALCULATE_ADJUSTMENTS", 'N');
				GridTabUtil.refreshTab(p_grdTab_mTab, 6);
				System.out.println("@@@@@@@@@@@@@@@@ flag_Ro==============1:");
			} else {
				query = "update CP_CATEGORY set FLAG_RO = 0 where CU_NAMECONTACTS_DETAIL_ID="
						+ header_id + "";
				System.out.println("Query By AQ ...." + query);
				stm.executeUpdate(query);
				// GridTabUtil.refreshTab(p_grdTab_mTab, 3);
				p_grdTab_mTab.dataSave(true);
				// ----------------------------
				int flag = 0;
				p_grdTab_mTab.setValue("FLAG", (double) flag);
				p_grdTab_mTab.setValue("CALCULATE_ADJUSTMENTS", 'Y');
				GridTabUtil.refreshTab(p_grdTab_mTab, 5);
				GridTabUtil.refreshTab(p_grdTab_mTab, 6); // must change
				GridTabUtil.refreshTab(p_grdTab_mTab, 8);
				GridTabUtil.refreshTab(p_grdTab_mTab, 9);
				System.out.println("@@@@@@@@@@@@@@@@ flag_Ro==============0:");
			}
		} catch (Exception e) {
			e.printStackTrace();
			return "";
		}
		return "";
	}// end of method

	    public String pbl_str_ChargedForCS(Properties p_ctx, int p_int_WindowNo,  
//			public String pbl_str_saveValue(Properties p_ctx, int p_int_WindowNo,
					GridTab p_grdTab_mTab, GridField p_grdFld_mField, Object p_obj_value) {
				System.out.println("@{}{}{}{}{}}{} Billing Month Callout :-"
						+ p_obj_value);
				
				int	int_offPeakKwh    = 0 ,int_PeakKwh = 0, int_KwhTotal = 0  ;
				if (p_obj_value == null || p_obj_value.toString().equals("0")) {
					return "";

				}// end if
				try {
					System.out.println("p_obj_value:  " + p_obj_value.toString());
					int header_id = Integer.parseInt(p_grdTab_mTab.getValue(
							"CU_NAMECONTACTS_DETAIL_ID").toString());
					System.out.println("header_id::  " + header_id);

					p_grdTab_mTab.dataSave(false);
					
					
					int intCsCenter = 0 ;
					try{
					 intCsCenter = Integer.parseInt(p_grdTab_mTab.getValue(
							"SETCENTER").toString());
					System.out.println("SETCENTER:  " + intCsCenter);
					}catch(NullPointerException e) {
						intCsCenter = 0 ;
						System.out.println("NullPointerException thrown!");
					}
					
					if (intCsCenter ==0) return ""; // if user are other the CS center then will rollback 
					

					int BillingMonth = Integer.parseInt(p_grdTab_mTab.getValue(
							"BILLING_MONTH").toString());
					System.out.println("BillingMonth:  " + BillingMonth);
					int NoOfMonth = 0 ;
					try{
					 NoOfMonth = Integer.parseInt(p_grdTab_mTab.getValue(
							"NOOFMONTHS").toString());
					}catch(NullPointerException e) {
						NoOfMonth = 0 ;
						System.out.println("NullPointerException thrown!");
					}

					System.out.println("NOOFMONTHS:  " + NoOfMonth);
					
				
             
					
				   
					
					String str_category = "" , str_customer_id = "";
					Statement stm = DB.createStatement();
					String query = "", str_custQuery = "";
					query = "select CATEGORY_LIST from CP_CATEGORY where CU_NAMECONTACTS_DETAIL_ID = "
							+ header_id + "";
					System.out.println("Query  :" + query);
					ResultSet rs = stm.executeQuery(query);
					System.out.println("Query executed :" + query);

					if (rs.next()) {
						str_category = rs.getString(1);
						System.out.println("@@@@@@@@@@@@ str_category = "
								+ str_category);
					}
					
					str_custQuery =	"select CUSTOMERID  From cu_namecontacts_detail where CU_NAMECONTACTS_DETAIL_ID = "+header_id;
					
					ResultSet rs1 = stm.executeQuery(str_custQuery);
					System.out.println("Query executed :" + str_custQuery);

					if (rs1.next()) {
						str_customer_id = rs1.getString(1);
						System.out.println("@@@@@@@@@@@@ str_customer_id = "
								+ str_customer_id);
					}
					String str_deleteFrom = " delete from CP_TOTALUNITS_CHARGED where  CU_NAMECONTACTS_DETAIL_ID = "+header_id;
					doc_userData.setQuery(str_deleteFrom) ;
					doc_userData.executeQuery ();
				if(str_category.equalsIgnoreCase("A")) {
	 
					 String str_unitCharged =	" select   \n"+ 
					         "  nvl(sum(case when umrmd_setno = 1  then umrmd_unitstobebilled end) ,0) offpeak_kwh , \n"+ 
					         "  nvl(sum(case when umrmd_setno = 2  then umrmd_unitstobebilled end) ,0) peak_kwh , \n"+
					         "  nvl(sum(umrmd_unitstobebilled) ,0) total_kwh , \n"+ 
					       "  from tbl_doc_index \n"+ 
					    "  inner join LESCOPROD.TBL_MRDETAIL on umrd_doc_id_Ref = doc_id and TBL_DOC_INDEX.DOC_CURRENTVERSION = umrd_version  \n"+ 
					    "  inner join LESCOPROD.TBL_MRMETERDETAIL on umrmd_umrd_id_Ref = umrd_Id  \n"+ 
					    "  where umrmd_metercategory = 1 " +
					    " and umrd_cust_id_Ref = "+str_customer_id+" " +
					    " and doc_billcyc_id_Ref  between  "+BillingMonth+"-"+NoOfMonth+" AND  "+BillingMonth+"  and doc_docs_id_Ref = 6 and doc_doct_id_Ref in (4,5,6) \n"+ 
					    "  group by umrd_cust_id_Ref " ;
					
					doc_userData.addNewTable("UNITSHISTORY",str_unitCharged) ;
					
					if (doc_userData.isNextRowAvailable("UNITSHISTORY")){
													
						 	int_offPeakKwh    = Integer.parseInt(doc_userData.getData("UNITSHISTORY","offpeak_kwh"))  ;
						 	int_PeakKwh       = Integer.parseInt(doc_userData.getData("UNITSHISTORY","peak_kwh"))  ;
						 	int_KwhTotal      = Integer.parseInt(doc_userData.getData("UNITSHISTORY","total_kwh"))  ;						 
					}
										 		 		 

				}

					
					if (str_category.equalsIgnoreCase("F") && BillingMonth <= 23) {
						query = "update CP_CATEGORY set FLAG_RO = 1 where CU_NAMECONTACTS_DETAIL_ID="
								+ header_id + "";
						System.out.println("Query By AQ ...." + query);
						stm.executeUpdate(query);
						// GridTabUtil.refreshTab(p_grdTab_mTab, 3);
						p_grdTab_mTab.dataSave(true);

						// ----------------------------
						int flag = 1;
						p_grdTab_mTab.setValue("FLAG", (double) flag);
						p_grdTab_mTab.setValue("CALCULATE_ADJUSTMENTS", 'N');
						GridTabUtil.refreshTab(p_grdTab_mTab, 6);
						System.out.println("@@@@@@@@@@@@@@@@ flag_Ro==============1:");
					} else {
						query = "update CP_CATEGORY set FLAG_RO = 0 where CU_NAMECONTACTS_DETAIL_ID="
								+ header_id + "";
						System.out.println("Query By AQ ...." + query);
						stm.executeUpdate(query);
						// GridTabUtil.refreshTab(p_grdTab_mTab, 3);
						p_grdTab_mTab.dataSave(true);
						// ----------------------------
						int flag = 0;
						
//						-------- set values 
						
						p_grdTab_mTab.setValue("UNITS_CHARGED_OFFPEAK_KWH", int_offPeakKwh);
						p_grdTab_mTab.setValue("UNITS_CHARGED_PEAK_KWH", int_PeakKwh);
						p_grdTab_mTab.setValue("UNITS_CHARGED", int_KwhTotal);
						
//						end set values ....... 
						
						p_grdTab_mTab.setValue("FLAG", (double) flag);
						p_grdTab_mTab.setValue("CALCULATE_ADJUSTMENTS", 'Y');
						GridTabUtil.refreshTab(p_grdTab_mTab, 6); // must change

						System.out.println("@@@@@@@@@@@@@@@@ flag_Ro==============0:");
					}
				} catch (Exception e) {
					e.printStackTrace();
					return "";
				}
				return "";
			}// end of method

	    public String pbl_str_saveValueCS(Properties p_ctx, int p_int_WindowNo,
				GridTab p_grdTab_mTab, GridField p_grdFld_mField, Object p_obj_value) {
			System.out.println(" @{}{}{}{}{}}{} Billing Month Callout pbl_str_saveValueCS :"
					+ p_obj_value);
			
			int	int_offPeakKwh    = 0 ,int_PeakKwh = 0, int_KwhTotal = 0  ;
			if (p_obj_value == null || p_obj_value.toString().equals("0")) {
				return "";

			}// end if
			try {
				System.out.println("p_obj_value:  " + p_obj_value.toString());
				int header_id = Integer.parseInt(p_grdTab_mTab.getValue(
						"CU_NAMECONTACTS_DETAIL_ID").toString());
				System.out.println("header_id:  " + header_id);

				p_grdTab_mTab.dataSave(false);

				int BillingMonth = Integer.parseInt(p_grdTab_mTab.getValue(
						"BILLING_MONTH").toString());
				System.out.println("BillingMonth:  " + BillingMonth);
				
				
				int NoOfMonth = 0 ;
				try{
				 NoOfMonth = Integer.parseInt(p_grdTab_mTab.getValue(
						"NOOFMONTHS").toString());
				}catch(NullPointerException e) {
					NoOfMonth = 0 ;
					System.out.println("NullPointerException thrown!");
				}

				System.out.println("NOOFMONTHS:  " + NoOfMonth);
				
				int NoOfMonthCheck = 0 ;
				try{
					NoOfMonthCheck = Integer.parseInt(p_grdTab_mTab.getValue(
						"NOOFMONTHS").toString());
				}catch(NullPointerException e) {
					NoOfMonthCheck = 0 ;
					System.out.println("NullPointerException thrown!");
				}

				System.out.println("NoOfMonthCheck:  " + NoOfMonthCheck);
				
				
				
				int intCsCenter = 0 ;
				try{
				 intCsCenter = Integer.parseInt(p_grdTab_mTab.getValue(
						"SETCENTER").toString());
				System.out.println("SETCENTER:  " + intCsCenter);
				}catch(NullPointerException e) {
					intCsCenter = 0 ;
					System.out.println("NullPointerException thrown!");
				}
				
			
				
//				int NoOfMonth = Integer.parseInt(p_grdTab_mTab.getValue(
//						"NOOFMONTHS").toString());
//				System.out.println("NOOFMONTHS:  " + NoOfMonth);

				String str_category = "" , str_customer_id = "";
				Statement stm = DB.createStatement();
				String query = "", str_custQuery = "";
				query = "select CATEGORY_LIST from CP_CATEGORY where CU_NAMECONTACTS_DETAIL_ID = "
						+ header_id + "";
				System.out.println("Query  :" + query);
				ResultSet rs = stm.executeQuery(query);
				System.out.println("Query executed :" + query);

				if (rs.next()) {
					str_category = rs.getString(1);
					System.out.println("@@@@@@@@@@@@ str_category = "
							+ str_category);
				}
												
			System.out.println(" intCsCenter **********  "+intCsCenter);
				
		if (intCsCenter ==0){
				
				if (str_category.equalsIgnoreCase("F") && BillingMonth <= 23) {
					query = "update CP_CATEGORY set FLAG_RO = 1 where CU_NAMECONTACTS_DETAIL_ID="
							+ header_id + "";
					System.out.println("Query By AQ ...." + query);
					stm.executeUpdate(query);
					// GridTabUtil.refreshTab(p_grdTab_mTab, 3);
					p_grdTab_mTab.dataSave(true);

					// ----------------------------
					int flag = 1;
					p_grdTab_mTab.setValue("FLAG", (double) flag);
					p_grdTab_mTab.setValue("CALCULATE_ADJUSTMENTS", 'N');
					GridTabUtil.refreshTab(p_grdTab_mTab, 6);
					System.out.println("@@@@@@@@@@@@@@@@ flag_Ro=============1:");
				} else {
					query = "update CP_CATEGORY set FLAG_RO = 0 where CU_NAMECONTACTS_DETAIL_ID="
							+ header_id + "";
					System.out.println("Query By AQ ...." + query);
					stm.executeUpdate(query);
					// GridTabUtil.refreshTab(p_grdTab_mTab, 3);
					p_grdTab_mTab.dataSave(true);
					// ----------------------------
					int flag = 0;
					p_grdTab_mTab.setValue("FLAG", (double) flag);
					p_grdTab_mTab.setValue("CALCULATE_ADJUSTMENTS", 'Y');
					GridTabUtil.refreshTab(p_grdTab_mTab, 6);
					System.out.println("@@@@@@@@@@@@@@@@ flag_Ro==============0:");
				}
				
			  }
		    if (intCsCenter ==1 ){
		    	 
		    	System.out.println("NoOfMonthCheck  "+NoOfMonthCheck +"  , NoOfMonth is "+NoOfMonth+"   ")  ;
		    	
		    	str_custQuery =	"select CUSTOMERID  From cu_namecontacts_detail where CU_NAMECONTACTS_DETAIL_ID = "+header_id;
				
				ResultSet rs1 = stm.executeQuery(str_custQuery);
				System.out.println("Query executed :" + str_custQuery);
				
				System.out.println("intCsCenter is ******** :" + intCsCenter);

				if (rs1.next()) {
					str_customer_id = rs1.getString(1);
					System.out.println("@@@@@@@@@@@@ str_customer_id = "
							+ str_customer_id);
				}
				String str_deleteFrom = " delete from CP_TOTALUNITS_CHARGED where  CU_NAMECONTACTS_DETAIL_ID = "+header_id;
				doc_userData.setQuery(str_deleteFrom) ;
				doc_userData.executeQuery ();
			if(str_category.equalsIgnoreCase("A")) {
 
				 String str_unitCharged =	" select   \n"+ 
				         "  nvl(sum(case when umrmd_setno = 1  then umrmd_unitstobebilled end) ,0) offpeak_kwh , \n"+ 
				         "  nvl(sum(case when umrmd_setno = 2  then umrmd_unitstobebilled end) ,0) peak_kwh , \n"+
				         "  nvl(sum(umrmd_unitstobebilled) ,0) total_kwh , \n"+ 
				       "  from tbl_doc_index \n"+ 
				    "  inner join LESCOPROD.TBL_MRDETAIL on umrd_doc_id_Ref = doc_id and TBL_DOC_INDEX.DOC_CURRENTVERSION = umrd_version  \n"+ 
				    "  inner join LESCOPROD.TBL_MRMETERDETAIL on umrmd_umrd_id_Ref = umrd_Id  \n"+ 
				    "  where umrmd_metercategory = 1 " +
				    " and umrd_cust_id_Ref = "+str_customer_id+" " +
				    " and doc_billcyc_id_Ref  between  "+BillingMonth+"-"+NoOfMonth+" AND  "+BillingMonth+"  and doc_docs_id_Ref = 6 and doc_doct_id_Ref in (4,5,6) \n"+ 
				    "  group by umrd_cust_id_Ref " ;
				 
				 System.out.println("str_unitCharged is **********   \n"+str_unitCharged);
				
				doc_userData.addNewTable("UNITSHISTORY",str_unitCharged) ;
				
				if (doc_userData.isNextRowAvailable("UNITSHISTORY")){
												
					 	int_offPeakKwh    = Integer.parseInt(doc_userData.getData("UNITSHISTORY","offpeak_kwh"))  ;
					 	int_PeakKwh       = Integer.parseInt(doc_userData.getData("UNITSHISTORY","peak_kwh"))  ;
					 	int_KwhTotal      = Integer.parseInt(doc_userData.getData("UNITSHISTORY","total_kwh"))  ;						 
				}
									 		 		 

			}
		    	
			
			query = "update CP_CATEGORY set FLAG_RO = 0 where CU_NAMECONTACTS_DETAIL_ID="
					+ header_id + "";
			System.out.println("Query By  ....." + query);
			stm.executeUpdate(query);
			// GridTabUtil.refreshTab(p_grdTab_mTab, 3);
			p_grdTab_mTab.dataSave(true);
			// ----------------------------
			int flag = 0;
//			---------
			p_grdTab_mTab.setValue("FLAG", (double) flag);
			p_grdTab_mTab.setValue("CALCULATE_ADJUSTMENTS", 'Y');
			
			p_grdTab_mTab.setValue("UNITS_CHARGED_OFFPEAK_KWH", int_offPeakKwh);
			p_grdTab_mTab.setValue("UNITS_CHARGED_PEAK_KWH", int_PeakKwh);
			p_grdTab_mTab.setValue("UNITS_CHARGED", int_KwhTotal);
//			----------
			
			GridTabUtil.refreshTab(p_grdTab_mTab, 6);
			System.out.println("@@@@@@@@@@@@@@@@ flag_Ro=============0:");
			
			
			
		  }
		} catch (Exception e) {
				e.printStackTrace();
				return "";
			}
//	    }	
			
			return "";
		}// end of method

		

	public String pbl_str_saveValue_oldversion(Properties p_ctx, int p_int_WindowNo,
			GridTab p_grdTab_mTab, GridField p_grdFld_mField, Object p_obj_value) {
		System.out.println("@{}{}{}{}{}}{} Billing Month Callout :-"
				+ p_obj_value);
		if (p_obj_value == null || p_obj_value.toString().equals("0")) {
			return "";

		}// end if
		try {
			System.out.println("p_obj_value:  " + p_obj_value.toString());
			int header_id = Integer.parseInt(p_grdTab_mTab.getValue(
					"CU_NAMECONTACTS_DETAIL_ID").toString());
			System.out.println("header_id::  " + header_id);

			p_grdTab_mTab.dataSave(false);

			int BillingMonth = Integer.parseInt(p_grdTab_mTab.getValue(
					"BILLING_MONTH").toString());
			System.out.println("BillingMonth:  " + BillingMonth);
			int NoOfMonth = 0 ;
			try{
			 NoOfMonth = Integer.parseInt(p_grdTab_mTab.getValue(
					"NOOFMONTHS").toString());
			}catch(NullPointerException e) {
				NoOfMonth = 0 ;
				System.out.println("NullPointerException thrown!");
			}
			System.out.println("NOOFMONTHS:  " + NoOfMonth);


			String str_category = "" , str_customer_id = "";
			Statement stm = DB.createStatement();
			String query = "", str_custQuery = "";
			query = "select CATEGORY_LIST from CP_CATEGORY where CU_NAMECONTACTS_DETAIL_ID = "
					+ header_id + "";
			System.out.println("Query  :" + query);
			ResultSet rs = stm.executeQuery(query);
			System.out.println("Query executed :" + query);

			if (rs.next()) {
				str_category = rs.getString(1);
				System.out.println("@@@@@@@@@@@@ str_category = "
						+ str_category);
			}
			
			str_custQuery =	"select CUSTOMERID  From cu_namecontacts_detail where CU_NAMECONTACTS_DETAIL_ID = "+header_id;
			
			ResultSet rs1 = stm.executeQuery(str_custQuery);
			System.out.println("Query executed :" + str_custQuery);

			if (rs1.next()) {
				str_customer_id = rs1.getString(1);
				System.out.println("@@@@@@@@@@@@ str_customer_id = "
						+ str_customer_id);
			}
			String str_deleteFrom = " delete from CP_TOTALUNITS_CHARGED where  CU_NAMECONTACTS_DETAIL_ID = "+header_id;
			doc_userData.setQuery(str_deleteFrom) ;
			doc_userData.executeQuery ();
		if(str_category.equalsIgnoreCase("A")) {
			for ( int i =  0 ; i< NoOfMonth  ; i++){
			 int 	LoopBillingMonth = BillingMonth-i;
//				PblDocument doc_userData = new PblDocument();
			String str_unitCharged =	" select   \n"+ 
				         "  nvl(sum(case when umrmd_setno = 1 and umrmd_metercategory = 1 then umrmd_unitstobebilled end) ,0) offpeak_kwh , \n"+ 
				         "  nvl(sum(case when umrmd_setno = 2 and umrmd_metercategory = 1 then umrmd_unitstobebilled end) ,0) peak_kwh , \n"+ 
				         "  nvl(sum(case when umrmd_setno = 1 and umrmd_metercategory = 1 then umrmd_unitstobebilled end) ,0) + \n"+ 
				         "  nvl(sum(case when umrmd_setno = 2 and umrmd_metercategory = 1 then umrmd_unitstobebilled end) ,0) total_kwh , \n"+
				         "  nvl(sum(case when umrmd_setno = 1 and umrmd_metercategory = 2 then umrmd_unitstobebilled end) ,0) offpeak_kvarh , \n"+ 
				         "  nvl(sum(case when umrmd_setno = 2 and umrmd_metercategory = 2 then umrmd_unitstobebilled end) ,0) peak_kvarh , \n"+ 
				         "  nvl(sum(case when umrmd_setno = 1 and umrmd_metercategory = 3 then umrmd_unitstobebilled end) ,0) offpeak_mdi , \n"+ 
				         "  nvl(sum(case when umrmd_setno = 2 and umrmd_metercategory = 3 then umrmd_unitstobebilled end) ,0) peak_mdi , \n"+ 
				         "  nvl(sum(case when umrmd_setno = 3 and umrmd_metercategory = 1 then umrmd_unitstobebilled end) ,0) offpeak_kwh_export , \n"+ 
				         "  nvl(sum(case when umrmd_setno = 4 and umrmd_metercategory = 1 then umrmd_unitstobebilled end) ,0) peak_kwh_export , \n"+

						 "  nvl(sum(case when umrmd_setno = 3 and umrmd_metercategory = 1 then umrmd_unitstobebilled end) ,0) + \n"+ 
						 "  nvl(sum(case when umrmd_setno = 4 and umrmd_metercategory = 1 then umrmd_unitstobebilled end) ,0) total_kwh_export , \n"+ 
				         
				         "  nvl(sum(case when umrmd_setno = 3 and umrmd_metercategory = 2 then umrmd_unitstobebilled end) ,0) offpeak_kvarh_export , \n"+ 
				         "  nvl(sum(case when umrmd_setno = 4 and umrmd_metercategory = 2 then umrmd_unitstobebilled end) ,0) peak_kvarh_export , \n"+ 
				         "  nvl(sum(case when umrmd_setno = 3 and umrmd_metercategory = 3 then umrmd_unitstobebilled end) ,0) offpeak_mdi_export , \n"+ 
				         "  nvl(sum(case when umrmd_setno = 4 and umrmd_metercategory = 3 then umrmd_unitstobebilled end) ,0) peak_mdi_export , umrd_cust_id_Ref \n"+ 
				    "  from tbl_doc_index \n"+ 
				    "  inner join LESCOPROD.TBL_MRDETAIL on umrd_doc_id_Ref = doc_id and TBL_DOC_INDEX.DOC_CURRENTVERSION = umrd_version  \n"+ 
				    "  inner join LESCOPROD.TBL_MRMETERDETAIL on umrmd_umrd_id_Ref = umrd_Id  \n"+ 
				    "  where umrd_cust_id_Ref = "+str_customer_id+" and doc_billcyc_id_Ref = "+LoopBillingMonth+" and doc_docs_id_Ref = 6 and doc_doct_id_Ref in (4,5,6) \n"+ 
				    "  group by umrd_cust_id_Ref " ;
			doc_userData.setQuery(str_unitCharged) ;
		 int	int_offPeakKwh = Integer.parseInt(doc_userData.executeQuery ( 1 ));
		 int	int_PeakKwh = Integer.parseInt(doc_userData.executeQuery ( 2 ));
		 int	int_KwhTotal = Integer.parseInt(doc_userData.executeQuery ( 3 ));
		 int	int_offPeakKvarh = Integer.parseInt(doc_userData.executeQuery ( 4 ));
		 int	int_PeakKvarh = Integer.parseInt(doc_userData.executeQuery ( 5 ));
		 int	int_offPeakmdi = Integer.parseInt(doc_userData.executeQuery ( 6 ));
		 int	int_Peakmdi = Integer.parseInt(doc_userData.executeQuery ( 7 ));
		 
		 int	int_offPeakKwh_export = Integer.parseInt(doc_userData.executeQuery ( 8 ));
		 int	int_PeakKwh_export = Integer.parseInt(doc_userData.executeQuery ( 9 ));
		 int	int_KwhTotal_export = Integer.parseInt(doc_userData.executeQuery ( 10 ));
		 int	int_offPeakKvarh_export = Integer.parseInt(doc_userData.executeQuery ( 11 ));
		 int	int_PeakKvarh_export = Integer.parseInt(doc_userData.executeQuery ( 12 ));
		 int	int_offPeakmdi_export = Integer.parseInt(doc_userData.executeQuery ( 13 ));
		 int	int_Peakmdi_export = Integer.parseInt(doc_userData.executeQuery ( 14 ));
		 
	String insertQuery =	 " INSERT INTO CP_TOTALUNITS_CHARGED ( \n"+
		    "  CP_TOTALUNITS_CHARGED_ID, \n"+
		    "  CU_NAMECONTACTS_DETAIL_ID, \n"+
		    "  UNITS_CHARGED_OFFPEAK_KWH, \n"+
		    "  UNITS_CHARGED_PEAK_KWH, \n"+
		    "  UNITS_CHARGED_OFFPEAK_KVARH, \n"+
		    "  UNITS_CHARGED_PEAK_KVARH, \n"+
		    "  UNITS_CHARGED_OFFPEAK_MDI, \n"+		    
		    "  UNITS_CHARGED_PEAK_MDI, \n"+
		    "  READ_ONLY, \n"+
		    "  CONNECTION_TYPE, \n"+
		    "  UNITS_CHARGED, \n"+
		     "ISACTIVE,\n"+
			    "AD_CLIENT_ID,\n"+
			    "AD_ORG_ID,\n"+
			    "CREATED,\n"+
			    "UPDATED,\n"+
			    "CREATEDBY,\n"+
			    "UPDATEDBY,\n"+
            "  UNITS_CHARGED_OFFPEAK_KWHNM, \n"+"  UNITS_CHARGED_PEAK_KWHNM, \n"+ "  UNITS_CHARGEDNM, \n"+"  UNITS_CHARGED_OFFPEAK_KVARHNM, \n"+
		    "  UNITS_CHARGED_PEAK_KVARHNM, \n"+
		    "  UNITS_CHARGED_OFFPEAK_MDINM, \n"+		   
		    "  UNITS_CHARGED_PEAK_MDINM, \n"+
		    
		    "  IS_CTA_ID_REF, \n"+
		  
		    "  BILLING_MONTH \n"+
		" ) VALUES (  CP_TOTALUNITS_CHARGED_ID.nextval , "+header_id+" , "+int_offPeakKwh+" , "+int_PeakKwh+" , "+int_offPeakKvarh+" , "+int_PeakKvarh+" , "+int_offPeakmdi+" ," +
				" \n "+int_Peakmdi+" , '', '',"+int_KwhTotal+" ,'Y' , 0 , 0 ,sysdate , sysdate ,0,0, "+int_offPeakKwh_export+" ,"+int_PeakKwh_export+","+int_KwhTotal_export+"," +
						" "+int_offPeakKvarh_export+","+int_PeakKvarh_export+", "+int_offPeakmdi_export+", "+int_Peakmdi_export+",1,"+LoopBillingMonth+" \n"+		    
		"  ) ";
	
		doc_userData.setQuery(insertQuery) ;
		doc_userData.executeQuery ();
	
			}
		}
		else {
			for ( int i =  0 ; i< NoOfMonth  ; i++){
				 int 	LoopBillingMonth = BillingMonth-i;
//					PblDocument doc_userData = new PblDocument();
				String str_unitCharged =	" select   \n"+ 
					         "  nvl(sum(case when umrmd_setno = 1 and umrmd_metercategory = 1 then umrmd_unitstobebilled end) ,0) offpeak_kwh , \n"+ 
					         "  nvl(sum(case when umrmd_setno = 2 and umrmd_metercategory = 1 then umrmd_unitstobebilled end) ,0) peak_kwh , \n"+ 
					         "  nvl(sum(case when umrmd_setno = 1 and umrmd_metercategory = 1 then umrmd_unitstobebilled end) ,0) + \n"+ 
					         "  nvl(sum(case when umrmd_setno = 2 and umrmd_metercategory = 1 then umrmd_unitstobebilled end) ,0) total_kwh , \n"+
					         "  nvl(sum(case when umrmd_setno = 1 and umrmd_metercategory = 2 then umrmd_unitstobebilled end) ,0) offpeak_kvarh , \n"+ 
					         "  nvl(sum(case when umrmd_setno = 2 and umrmd_metercategory = 2 then umrmd_unitstobebilled end) ,0) peak_kvarh , \n"+ 
					         "  nvl(sum(case when umrmd_setno = 1 and umrmd_metercategory = 3 then umrmd_unitstobebilled end) ,0) offpeak_mdi , \n"+ 
					         "  nvl(sum(case when umrmd_setno = 2 and umrmd_metercategory = 3 then umrmd_unitstobebilled end) ,0) peak_mdi , \n"+ 
					         " umrd_cust_id_Ref \n"+ 
					    "  from tbl_doc_index \n"+ 
					    "  inner join LESCOPROD.TBL_MRDETAIL on umrd_doc_id_Ref = doc_id and TBL_DOC_INDEX.DOC_CURRENTVERSION = umrd_version  \n"+ 
					    "  inner join LESCOPROD.TBL_MRMETERDETAIL on umrmd_umrd_id_Ref = umrd_Id  \n"+ 
					    "  where umrd_cust_id_Ref = "+str_customer_id+" and doc_billcyc_id_Ref = "+LoopBillingMonth+" and doc_docs_id_Ref = 6 and doc_doct_id_Ref in (4,5,6) \n"+ 
					    "  group by umrd_cust_id_Ref " ;
				doc_userData.setQuery(str_unitCharged) ;
			 int	int_offPeakKwh = Integer.parseInt(doc_userData.executeQuery ( 1 ));
			 int	int_PeakKwh = Integer.parseInt(doc_userData.executeQuery ( 2 ));
			 int	int_KwhTotal = Integer.parseInt(doc_userData.executeQuery ( 3 ));
			 int	int_offPeakKvarh = Integer.parseInt(doc_userData.executeQuery ( 4 ));
			 int	int_PeakKvarh = Integer.parseInt(doc_userData.executeQuery ( 5 ));
			 int	int_offPeakmdi = Integer.parseInt(doc_userData.executeQuery ( 6 ));
			 int	int_Peakmdi = Integer.parseInt(doc_userData.executeQuery ( 7 ));
			 			 
		String insertQuery =	 " INSERT INTO CP_TOTALUNITS_CHARGED ( \n"+
			    "  CP_TOTALUNITS_CHARGED_ID, \n"+
			    "  CU_NAMECONTACTS_DETAIL_ID, \n"+
			    "  UNITS_CHARGED_OFFPEAK_KWH, \n"+
			    "  UNITS_CHARGED_PEAK_KWH, \n"+
			    "  UNITS_CHARGED_OFFPEAK_KVARH, \n"+
			    "  UNITS_CHARGED_PEAK_KVARH, \n"+
			    "  UNITS_CHARGED_OFFPEAK_MDI, \n"+		    
			    "  UNITS_CHARGED_PEAK_MDI, \n"+
			    "  READ_ONLY, \n"+
			    "  CONNECTION_TYPE, \n"+
			    "  UNITS_CHARGED, \n"+
			     "ISACTIVE,\n"+
				    "AD_CLIENT_ID,\n"+
				    "AD_ORG_ID,\n"+
				    "CREATED,\n"+
				    "UPDATED,\n"+
				    "CREATEDBY,\n"+
				    "UPDATEDBY,\n"+
	            "  UNITS_CHARGED_OFFPEAK_KWHNM, \n"+"  UNITS_CHARGED_PEAK_KWHNM, \n"+ "  UNITS_CHARGEDNM, \n"+"  UNITS_CHARGED_OFFPEAK_KVARHNM, \n"+
			    "  UNITS_CHARGED_PEAK_KVARHNM, \n"+
			    "  UNITS_CHARGED_OFFPEAK_MDINM, \n"+		   
			    "  UNITS_CHARGED_PEAK_MDINM, \n"+
			    
			    "  IS_CTA_ID_REF, \n"+
			  
			    "  BILLING_MONTH \n"+
			" ) VALUES (  CP_TOTALUNITS_CHARGED_ID.nextval , "+header_id+" , "+int_offPeakKwh+" , "+int_PeakKwh+" , "+int_offPeakKvarh+" , "+int_PeakKvarh+" , "+int_offPeakmdi+" ," +
					" \n "+int_Peakmdi+" , '', '',"+int_KwhTotal+" ,'Y' , 0 , 0 ,sysdate , sysdate ,0,0, 0 ,0,0," +
							" 0,0, 0, 0,1,"+LoopBillingMonth+" \n"+		    
			"  ) ";
		
			doc_userData.setQuery(insertQuery) ;
			doc_userData.executeQuery ();
		
				}
			
		}
			
			if (str_category.equalsIgnoreCase("F") && BillingMonth <= 23) {
				query = "update CP_CATEGORY set FLAG_RO = 1 where CU_NAMECONTACTS_DETAIL_ID="
						+ header_id + "";
				System.out.println("Query By AQ ...." + query);
				stm.executeUpdate(query);
				// GridTabUtil.refreshTab(p_grdTab_mTab, 3);
				p_grdTab_mTab.dataSave(true);

				// ----------------------------
				int flag = 1;
				p_grdTab_mTab.setValue("FLAG", (double) flag);
				p_grdTab_mTab.setValue("CALCULATE_ADJUSTMENTS", 'N');
				GridTabUtil.refreshTab(p_grdTab_mTab, 6);
				System.out.println("@@@@@@@@@@@@@@@@ flag_Ro==============1:");
			} else {
				query = "update CP_CATEGORY set FLAG_RO = 0 where CU_NAMECONTACTS_DETAIL_ID="
						+ header_id + "";
				System.out.println("Query By AQ ...." + query);
				stm.executeUpdate(query);
				// GridTabUtil.refreshTab(p_grdTab_mTab, 3);
				p_grdTab_mTab.dataSave(true);
				// ----------------------------
				int flag = 0;
				p_grdTab_mTab.setValue("FLAG", (double) flag);
				p_grdTab_mTab.setValue("CALCULATE_ADJUSTMENTS", 'Y');
				GridTabUtil.refreshTab(p_grdTab_mTab, 5);
				GridTabUtil.refreshTab(p_grdTab_mTab, 6); // must change
				GridTabUtil.refreshTab(p_grdTab_mTab, 8);
				GridTabUtil.refreshTab(p_grdTab_mTab, 9);
				System.out.println("@@@@@@@@@@@@@@@@ flag_Ro==============0:");
			}
		} catch (Exception e) {
			e.printStackTrace();
			return "";
		}
		return "";
	}// end of method

	public String pbl_str_Select_unSelectAll(Properties p_ctx,
			int p_int_WindowNo, GridTab p_grdTab_mTab,
			GridField p_grdFld_mField, Object p_obj_value) {
		System.out.println("@{}{}{}{}{}}{} Select_unSelectAll Call out :"
				+ p_obj_value);
		if (p_obj_value == null) {
			return "";

		}// end if
		try {
			int header_id = Integer.parseInt(p_grdTab_mTab.getValue(
					"CS_QUEUEFILTER_ID").toString());
			System.out.println("header_id:  " + header_id);
			String selectAll = p_grdTab_mTab.getValue("SELECT_ALL").toString();
			System.out.println("selectAll:  " + selectAll);
			String unSelectAll = p_grdTab_mTab.getValue("UNSELECT_ALL")
					.toString();
			System.out.println("unSelectAll:  " + unSelectAll);

			Statement stm = DB.createStatement();

			String query = "";
			/*
			 * int selectAll = 0, unSelectAll = 0; query =
			 * "select SELECT_ALL,UNSELECT_ALL from CS_QUEUEBUTTONS where CS_QUEUEFILTER_ID = "
			 * +header_id+""; System.out.println("Query  :"+query); ResultSet
			 * rs=stm.executeQuery(query); if (rs.next()) { selectAll=rs.get
			 * (1); System.out.println("@@@@@@@@@@@@ selectAll = "+selectAll);
			 * unSelectAll=rs.getInt(2);
			 * System.out.println("@@@@@@@@@@@@ unSelectAll = "+unSelectAll); }
			 */
			if ((selectAll.equals("Y") || selectAll.equals("true"))
					&& (unSelectAll.equals("N") || unSelectAll.equals("false"))) {
				query = "update CS_QUEUEBUTTONS set SELECT_ALL = 'Y',UNSELECT_ALL = 'N' where CS_QUEUEFILTER_ID = "
						+ header_id + "";
				stm.executeUpdate(query);

				query = "update CS_Queue set SELECTED = 'Y' where CS_QUEUEFILTER_ID = "
						+ header_id + "";
				stm.executeUpdate(query);
				System.out.println("@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@ Query==="
						+ query);
				p_grdTab_mTab.dataSave(false);
				GridTabUtil.refreshTab(p_grdTab_mTab, 1);
				GridTabUtil.refreshTab(p_grdTab_mTab, 2);

			} else if ((unSelectAll.equals("Y") || unSelectAll.equals("true"))
					&& (selectAll.equals("N") || selectAll.equals("false"))) {
				query = "update CS_QUEUEBUTTONS set SELECT_ALL = 'N',UNSELECT_ALL = 'Y' where CS_QUEUEFILTER_ID = "
						+ header_id + "";
				stm.executeUpdate(query);

				query = "update CS_Queue set SELECTED = 'N' where CS_QUEUEFILTER_ID = "
						+ header_id + "";
				stm.executeUpdate(query);
				System.out.println("@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@ Query==="
						+ query);
				p_grdTab_mTab.dataSave(false);
				GridTabUtil.refreshTab(p_grdTab_mTab, 1);
				GridTabUtil.refreshTab(p_grdTab_mTab, 2);
			}

		} catch (Exception e) {
			e.printStackTrace();
			return "";
		}
		return "";
	}// end of method

	// / call out on advance sale tax

	public String buttonManager(Properties ctx, int WindowNo, GridTab mTab,
			GridField mField, Object value) {
		// data not refresshed start from here***************
		if (value == null)
			return "";
		int int_recID = Integer.parseInt(mTab.getValue(
				"ADV_SALETAX_QUEUE_TAB_ID").toString());
		System.out.println("************ In CMclientChecks in buttonManager");
		try {
			Statement st = DB.createStatement();
			ResultSet rs = st
					.executeQuery("SELECT COUNT(DISTINCT SELECTED) AS count FROM A_STAX_QUEUE_D_TAB WHERE   SELECTED = 'Y' AND ADV_SALETAX_QUEUE_TAB_ID = "
							+ int_recID);
			System.out
					.println("SELECT COUNT(DISTINCT SELECTED) AS count FROM A_STAX_QUEUE_D_TAB WHERE   SELECTED = 'Y' AND ADV_SALETAX_QUEUE_TAB_ID = "
							+ int_recID);
			int int_totalSelectedRows = 0;
			if (rs.next()) {
				int_totalSelectedRows = rs.getInt("count");
			}
			System.out.println("int_totalSelectedRows = "
					+ int_totalSelectedRows);
			int int_Doc_Status = 0, int_DistictStatusCounter = 0, submission_dou = 0;
			rs = st.executeQuery(" SELECT COUNT (DISTINCT ( CASE WHEN STATUS = 'Submitted' THEN 18  \n "
					+ "   WHEN  STATUS =  'Rejected' THEN 9  \n "
					+ "   WHEN  STATUS =  'Approved' THEN 10 END)) AS ADV_STATUS_ID FROM A_STAX_QUEUE_D_TAB WHERE   SELECTED = 'Y' AND ADV_SALETAX_QUEUE_TAB_ID = "
					+ int_recID);

			System.out
					.println(" SELECT COUNT (DISTINCT ( CASE WHEN STATUS = 'Submitted' THEN 18  \n "
							+ "   WHEN  STATUS =  'Rejected' THEN 9  \n "
							+ "   WHEN  STATUS =  'Approved' THEN 10 END)) AS ADV_STATUS_ID FROM A_STAX_QUEUE_D_TAB WHERE   SELECTED = 'Y' AND ADV_SALETAX_QUEUE_TAB_ID = "
							+ int_recID);

			if (rs.next())
				int_DistictStatusCounter = rs.getInt(1);
			System.out.println("int_DistictStatusCounter = "
					+ int_DistictStatusCounter);

			// /// submssion

			rs = st.executeQuery(" SELECT COUNT ( ( CASE WHEN STATUS = 'Submitted' THEN 18 \n "
					+ "  WHEN  STATUS =  'Rejected' THEN 9 \n "
					+ "  WHEN  STATUS =  'Approved' THEN 10 END)) AS ADV_STATUS_ID FROM A_STAX_QUEUE_D_TAB WHERE  STATUS = 'Submitted' and    SELECTED = 'Y' AND ADV_SALETAX_QUEUE_TAB_ID = "
					+ int_recID);

			System.out
					.println(" SELECT COUNT ( ( CASE WHEN STATUS = 'Submitted' THEN 18 \n "
							+ "  WHEN  STATUS =  'Rejected' THEN 9 \n "
							+ "  WHEN  STATUS =  'Approved' THEN 10 END)) AS ADV_STATUS_ID FROM A_STAX_QUEUE_D_TAB WHERE  STATUS = 'Submitted' and    SELECTED = 'Y' AND ADV_SALETAX_QUEUE_TAB_ID ="
							+ int_recID);
			if (rs.next())
				submission_dou = rs.getInt(1);
			System.out.println("int_Doc_Status = " + int_Doc_Status);

			// /
			rs = st.executeQuery(" SELECT DISTINCT  CASE WHEN STATUS = 'Submitted' THEN 18  \n "
					+ "   WHEN  STATUS =  'Rejected' THEN 9  \n "
					+ "   WHEN  STATUS =  'Approved' THEN 10 END AS ADV_STATUS_ID FROM A_STAX_QUEUE_D_TAB WHERE   SELECTED = 'Y' AND ADV_SALETAX_QUEUE_TAB_ID ="
					+ int_recID);

			System.out
					.println(" SELECT DISTINCT  CASE WHEN STATUS = 'Submitted' THEN 18  \n "
							+ "   WHEN  STATUS =  'Rejected' THEN 9  \n "
							+ "   WHEN  STATUS =  'Approved' THEN 10 END AS ADV_STATUS_ID FROM A_STAX_QUEUE_D_TAB WHERE   SELECTED = 'Y' AND ADV_SALETAX_QUEUE_TAB_ID ="
							+ int_recID);
			if (rs.next())
				int_Doc_Status = rs.getInt(1);
			System.out.println("int_Doc_Status = " + int_Doc_Status);

			// //

			if (submission_dou > 1 || int_DistictStatusCounter > 1) {
				st.executeUpdate("UPDATE A_STAX_APPROVAL_TAB SET REJECT = 'Y' , APPROVE = 'N' WHERE ADV_SALETAX_QUEUE_TAB_ID = "
						+ int_recID);
				System.out
						.println("UPDATE A_STAX_APPROVAL_TAB SET REJECT = 'Y' , APPROVE = 'N' WHERE ADV_SALETAX_QUEUE_TAB_ID = "
								+ int_recID);
			} else if (int_totalSelectedRows == 1 && int_Doc_Status == 18) {
				st.executeUpdate("UPDATE A_STAX_APPROVAL_TAB SET REJECT = 'Y' , APPROVE = 'Y' WHERE ADV_SALETAX_QUEUE_TAB_ID =  "
						+ int_recID);
				System.out
						.println("UPDATE A_STAX_APPROVAL_TAB SET REJECT = 'Y' , APPROVE = 'Y' WHERE ADV_SALETAX_QUEUE_TAB_ID =  "
								+ int_recID);
			} else if (int_totalSelectedRows > 1 && int_Doc_Status == 18) {
				st.executeUpdate("UPDATE A_STAX_APPROVAL_TAB SET REJECT = 'Y' , APPROVE = 'N' WHERE ADV_SALETAX_QUEUE_TAB_ID =  "
						+ int_recID);
				System.out
						.println("UPDATE A_STAX_APPROVAL_TAB SET REJECT = 'Y' , APPROVE = 'N' WHERE ADV_SALETAX_QUEUE_TAB_ID =  "
								+ int_recID);
			} else if (int_totalSelectedRows >= 1 && int_Doc_Status == 10) {
				st.executeUpdate("UPDATE A_STAX_APPROVAL_TAB SET REJECT = 'N' , APPROVE = 'N' WHERE ADV_SALETAX_QUEUE_TAB_ID =  "
						+ int_recID);
				System.out
						.println("UPDATE A_STAX_APPROVAL_TAB SET REJECT = 'N' , APPROVE = 'N' WHERE ADV_SALETAX_QUEUE_TAB_ID =  "
								+ int_recID);
			}
			// / submisson

			else if (int_totalSelectedRows == 1 && int_Doc_Status == 18) {
				st.executeUpdate("UPDATE A_STAX_APPROVAL_TAB SET REJECT = 'Y' , APPROVE = 'Y' WHERE ADV_SALETAX_QUEUE_TAB_ID =  "
						+ int_recID);
				System.out
						.println("UPDATE A_STAX_APPROVAL_TAB SET REJECT = 'Y' , APPROVE = 'Y' WHERE ADV_SALETAX_QUEUE_TAB_ID =  "
								+ int_recID);
			}

			// / end here

			else {
				st.executeUpdate("UPDATE A_STAX_APPROVAL_TAB SET REJECT = 'N' , APPROVE = 'N' WHERE ADV_SALETAX_QUEUE_TAB_ID =  "
						+ int_recID);
			}
			// if (int_totalSelectedRows == 1 && int_Doc_Status != 1)
			// {
			// st.executeUpdate("update mr_cp_tab3 set VIEW_DETAILS = 'Y' where MR_CP_TAB1_ID = "+
			// int_recID);
			// //System.out.println("update mr_cp_tab3 set VIEW_DETAILS = 'Y' where MR_CP_TAB1_ID = "+
			// int_recID);
			// }

			GridTabUtil.refreshTab(mTab, 2);
			GridTabUtil.refreshTab(mTab, 3);
		}

		catch (Exception e) {
			e.printStackTrace();
			System.out.println("on error");
			GridTabUtil.refreshTab(mTab, 2);
			// GridTabUtil.refreshTab(mTab, 3);
		}

		return "";
	}

	// advacne sele tax call out end here

}// end of class