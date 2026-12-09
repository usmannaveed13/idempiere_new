package com.lesco.process.util.cu.ownership;

import java.util.ArrayList;

import com.lesco.process.process.cm.ErrorDescription;

/**
 * Port of Compiere <code>org.compiere.lesco.cls_BankGaurentee</code> (E:\lesco, 148 lines): bank guarantee checks of one CU_BG row
 * for the Submit of Change of Name (Ownership). Same logic and messages; the error texts are collected in the object (it starts with
 * the caller's text and is returned whole, as in Compiere), the codes go into the caller's list.
 * <p>
 * Kept as in Compiere: the "expected expiry date" of message 2315 uses days[newmonth] (index one too high: the day of the next month)
 * and a start date on the 1st of January gives month 12 = index 12, which throws ArrayIndexOutOfBoundsException; the caller then adds
 * error 2556 as Compiere did.
 */
public class cls_BankGaurentee {

	private String str_ErrorList;
	private final ArrayList<Integer> al_ErrorList;

	public cls_BankGaurentee(String p_str_Error_List, ArrayList<Integer> p_al_ErrorList) {
		str_ErrorList = p_str_Error_List;
		al_ErrorList = p_al_ErrorList;
	}

	/** was pbl_str_ValidateBankGaurentee: returns the whole error text */
	public String pbl_str_ValidateBankGaurentee(int Tariff_ID, String AppLatter, String str_IsBankGuarantee, String str_BG_Bank,
			String str_BG_Amount, String str_BG_StartDate, String str_BG_ExpiryDate, String str_CResult) {
		if (AppLatter.equalsIgnoreCase("G")) {
			if (Tariff_ID == 13 || Tariff_ID == 14 || Tariff_ID == 16 || Tariff_ID == 17) {
				if (str_IsBankGuarantee == null || !str_IsBankGuarantee.equalsIgnoreCase("Y")) {
					add(2302);
				} else {
					int hasDate = 1;
					if (null == str_BG_StartDate || str_BG_StartDate.trim().equals("")) {
						hasDate = 0;
						add(2305);
					}
					// Expiry Date
					if (null == str_BG_ExpiryDate || str_BG_ExpiryDate.trim().equals("")) {
						hasDate = 0;
						add(2308);
					}
					// 3 years check (CResult = 1 when EXPIRY_DATE = ADD_MONTHS(START_DATE,36)-1, computed by the CU_BG query)
					if (hasDate == 1) {
						String[] firstDate = str_BG_StartDate.split("-");
						int[] days = { 31, 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31 };
						int newyear;
						int newmonth;
						int newday;
						int day1 = Integer.parseInt(firstDate[2]);
						int month1 = Integer.parseInt(firstDate[1]);
						int year1 = Integer.parseInt(firstDate[0]);
						newyear = year1 + 3;
						newmonth = month1;
						if (day1 == 1) {
							newmonth -= 1;
							if (newmonth < 1) {
								newmonth = 12;
								newyear -= 1;
							}
							newday = days[newmonth]; // kept as in Compiere (see class comment)
						} else {
							newday = day1 - 1;
						}
						if (str_CResult.equals("0")) {
							add(2315);
							str_ErrorList += " Expiry Date should be " + newday + "-" + newmonth + "-" + newyear;
						}
					}
					// Bank Code Check
					if (null == str_BG_Bank || str_BG_Bank.trim().equals(""))
						add(2307);
					if (null == str_BG_Amount || str_BG_Amount.trim().equals(""))
						add(2303);
				}
			} else {
				if (str_IsBankGuarantee != null && str_IsBankGuarantee.equalsIgnoreCase("Y"))
					add(2312);
			}
		} else {
			if (str_IsBankGuarantee != null && str_IsBankGuarantee.equalsIgnoreCase("Y"))
				add(2300);
		}
		return str_ErrorList;
	}

	private void add(int code) {
		str_ErrorList += "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(code);
		al_ErrorList.add(code);
	}
}
