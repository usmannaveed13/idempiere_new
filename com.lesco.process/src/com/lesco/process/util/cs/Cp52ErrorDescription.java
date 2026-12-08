package com.lesco.process.util.cs;

import java.util.Hashtable;

/**
 * ported from E:\cs\ErrorDescription.java (org.compiere.cs.ErrorDescription): code to text map used by the CP-52 Submit
 * warnings and the FNC_SUBMIT_CP_52 return codes. Texts unchanged; javax.management.Attribute is replaced by a small holder.
 */
public class Cp52ErrorDescription
{
	private static class Attribute {
		private final String name;
		Attribute(String name, String value) { this.name = name; }
		String getName() { return name; }
	}

	static Hashtable<Integer, Attribute> ht_Errors = new Hashtable<Integer, Attribute>();

	public static String pbl_stc_getCompleteErrorDesc(int p_int_ErrCode)
	{
		pbl_bln_PrepareErrors();
		Attribute obj_erroratt = (Attribute)ht_Errors.get(p_int_ErrCode);
		if (obj_erroratt == null)
			return "Error Code ("+p_int_ErrCode+"): (no description)"; // Compiere: NullPointerException
		return "Error Code ("+p_int_ErrCode+"): "+(String)obj_erroratt.getName();
	}

	public static boolean pbl_bln_PrepareErrors()
	{
		try{
				/* Customer Services 5000 to 5999 */
				ht_Errors.put(5000,new Attribute("Extended Date Must be greater than Due date.","0" ) );
				ht_Errors.put(5001,new Attribute("Extended Date Must be less than or Equal to (Due date+10 Days).","0" ) ) ;
				ht_Errors.put(5002,new Attribute("Markup Amount Must be non-zero if applicable.","0" ) ) ;
				ht_Errors.put(5003,new Attribute("Invalid Document Status.Document Must be in (Prepare)/(Editing Allowed) Status.","0" ) ) ;
				ht_Errors.put(5004,new Attribute("Database or Required Fields Not Available.","0" ) ) ;
				ht_Errors.put(5005,new Attribute("Withdraw LPS Must Greater than Zero.","0" ) ) ;
				ht_Errors.put(5006,new Attribute("Withdraw LPS Must be less or equal to LPS.","0" ) ) ;
				ht_Errors.put(5007,new Attribute("No Data Change Found.","0" ) ) ;
				ht_Errors.put(5008,new Attribute("Due Date must be greater than Current date.","0" ) ) ;
				ht_Errors.put(5009,new Attribute("This Document enough time updated no more Updation Allowed.","0" ) ) ;
				ht_Errors.put(5010,new Attribute("Customer Record Not Found.","0" ) ) ;
				ht_Errors.put(5011,new Attribute("No. Record Exsisted.","0" ) ) ;
				ht_Errors.put(5012,new Attribute("No. of Instalment must be greater than one.","0" ) ) ;
				ht_Errors.put(5013,new Attribute("No. of Withdraw Installments must be less or equal to Total remaining Installments.","0" ) ) ;
				ht_Errors.put(5014,new Attribute("Corrected Reading must be greater than Previous Reading.","0" ) ) ;
				ht_Errors.put(5015,new Attribute("Unit Adjusted Must be Non Zero.","0" ) ) ;
				ht_Errors.put(5016,new Attribute("Please Enter Corrected Reading and than press Calculate Adjustment.","0" ) ) ;
				ht_Errors.put(5017,new Attribute("Adjusted units must be non zero.","1" ) ) ;
				ht_Errors.put(5018,new Attribute("There are no units press calculate adjustment button to verify.","0" ) ) ;
				ht_Errors.put(5019,new Attribute("Invalid Grade.","0" ) ) ;
				ht_Errors.put(5020,new Attribute("No.of Months should be less than or equal to 24.","0" ) ) ;
				ht_Errors.put(5021,new Attribute("Adjusted Amount must be the Multiple of 25(for Domestic Tariff) or 50((for all other tariffs).","0" ) ) ;
				ht_Errors.put(5022,new Attribute("No. of TV sets must be less or equal to Total No. of TV sets. in case of Credit.","0" ) ) ;
				ht_Errors.put(5023,new Attribute("Adjusted Amount must be Non-Zero.","0" ) ) ;
				ht_Errors.put(5024,new Attribute("No. of TV sets must be greater than Total No. of TV sets. in case of Debit.","0" ) ) ;
				ht_Errors.put(5025,new Attribute("WAPDA Employee Free Units must be greater than Zero.","0" ) ) ;
				ht_Errors.put(5026,new Attribute("Name must be non-blank.","0" ) ) ;
				ht_Errors.put(5027,new Attribute("Adjusted units must be less or equal to units billed.","0" ) ) ;
				ht_Errors.put(5028,new Attribute("From(Month) must be less than To(Month).","0" ) ) ;
				ht_Errors.put(5029,new Attribute("No. of Months Must be less or equal to 12 and must be greater than 1.","0" ) ) ;
				ht_Errors.put(5030,new Attribute("Please enter Valid Units and than Press Calculate Button.","0" ) ) ;
				ht_Errors.put(5031,new Attribute("Amount Must be Greater Then Zero.","0" ) ) ;
				ht_Errors.put(5032,new Attribute("Amount per Installment must be greater than zero.","0" ) ) ;
				ht_Errors.put(5033,new Attribute("Down Payment Must be less than Actual Amount to be paid.","0" ) ) ;
				ht_Errors.put(5034,new Attribute("No Record Selected.","0" ) ) ;
				ht_Errors.put(5035,new Attribute("No Due Date Found for the customer.","0" ) ) ;
				ht_Errors.put(5036,new Attribute("Invalid record.","0" ) ) ;
				ht_Errors.put(5037,new Attribute("Reading is exceeding the meter Range.","0" ) ) ;
				ht_Errors.put(5038,new Attribute("Only 500 Units can be Adjusted.","0" ) ) ;
				ht_Errors.put(5039,new Attribute("Due to change in units please press Calculate Adjustment button.","0" ) ) ;
				ht_Errors.put(5040,new Attribute("Down payment Must be greater than zero.","0" ) ) ;
				ht_Errors.put(5041,new Attribute("To Month can not greater than current billing month.","0" ) ) ;
				ht_Errors.put(5042,new Attribute("No Billing Month found for the customer.","0" ) ) ;
				ht_Errors.put(5043,new Attribute("Corrected Reading Can not be less than Previous Reading.","0" ) ) ;
				ht_Errors.put(5044,new Attribute("Balance Free Units must not exceed the yearly allowance.","0" ) ) ;
				ht_Errors.put(5045,new Attribute("Enter valid expiry/retirment Date.","0" ) ) ;
				ht_Errors.put(5046,new Attribute("Enter valid Date of Joining.","0" ) ) ;
				ht_Errors.put(5047,new Attribute("Enter valid EPF Number.","0" ) ) ;
				ht_Errors.put(5048,new Attribute("No WAPDA Employee record exsist.","0" ) ) ;
				ht_Errors.put(5049,new Attribute("Already a WAPDA Employee.","0" ) ) ;
				ht_Errors.put(5050,new Attribute("Installments remaining for the customer.","0" ) ) ;
				ht_Errors.put(5051,new Attribute("No Installments remaining for the Customer.","0" ) ) ;
				ht_Errors.put(5052,new Attribute("For WAPDA Employee customer's Tariff must be domestic.","0" ) ) ;
				ht_Errors.put(5053,new Attribute("Premises is locked.","0" ) ) ;
				ht_Errors.put(5054,new Attribute("Cash is already posted to this customer.","0" ) ) ;
				ht_Errors.put(5055,new Attribute("Data of Joining must be less or equal to currant Date.","0" ) ) ;
				ht_Errors.put(5056,new Attribute("Date of Retirement must be greater than date of Joining.","0" ) ) ;
				ht_Errors.put(5057,new Attribute("Enter valid Effective Date.","0" ) ) ;
				ht_Errors.put(5058,new Attribute("Effective Date must be greater than or equal to Date of Joining.","0" ) ) ;
				ht_Errors.put(5059,new Attribute("Select only one record.","0" ) ) ;
				ht_Errors.put(5060,new Attribute("PTV fee is not applicable to Govt customers.","0" ) ) ;
				ht_Errors.put(5061,new Attribute("This payment is under process to other customer.","0" ) ) ;
				ht_Errors.put(5062,new Attribute("EPF No. is already assigned.","0" ) ) ;
				ht_Errors.put(5063,new Attribute("Effective Date must be in the year.","0" ) ) ;
				ht_Errors.put(5064,new Attribute("Invalid change to Customer. Customer ID and Reference Number must be of the same customer. ","0" ) ) ;
				ht_Errors.put(5065,new Attribute("Invalid Document Status. Document Must be in Submited Status.","0" ) ) ;
				ht_Errors.put(5066,new Attribute("Invalid Document Status.","0" ) ) ;
				ht_Errors.put(5067,new Attribute("Form for this Customer is in process.","0" ) ) ;
				ht_Errors.put(5068,new Attribute("Please select User for pre-approved applications.","0" ) ) ;
				ht_Errors.put(5069,new Attribute("Memo # and Pre-Approved date must be given.","0" ) ) ;
				ht_Errors.put(5070,new Attribute("Total Account Balance is not Equal to Account at the time of Installment","0" ) ) ;
				ht_Errors.put(5071,new Attribute("Due Date Extension policy violated.(Only CEO can approve).","0" ) ) ;// Only CEO can approve
				ht_Errors.put(5072,new Attribute("Due Date Extension policy violated.(Only CEO, CSD, Mgr CS, SE, XEN, SDO, RO and AMCS can approve).","0" ) ) ;// Only CEO, CSD, Mgr CS, SE, XEN, SDO, RO and AMCS can approve
				ht_Errors.put(5073,new Attribute("Due Date Extension policy violated.(Only CEO, CSD, Mgr CS, SE and XEN can approve).","0" ) ) ;// Only CEO, CSD, Mgr CS, SE and XEN can approve
				ht_Errors.put(5074,new Attribute("Due Date Extension policy violated.(Only CEO, CSD, Mgr CS and SE can approve).","0" ) ) ;// Only CEO, CSD, Mgr CS and SE can approve
				ht_Errors.put(5075,new Attribute("Due Date Extension policy violated.(Only CEO and CSD can approve).","0" ) ) ;// Only CEO and CSD can approve
				ht_Errors.put(5076,new Attribute("EPF No. is already assigned.","0" ) ) ;
				ht_Errors.put(5077,new Attribute("Balance Units must be given.","0" ) ) ;
				ht_Errors.put(5078,new Attribute("Units To Be Charged Must be greater than or equal to Zero","1" ) ) ;
				ht_Errors.put(5079,new Attribute("Units Charged can not be greater than Already charged units","1" ) ) ;
				ht_Errors.put(5080,new Attribute("The some or all months are segregated before.","0" ) ) ;
				ht_Errors.put(5081,new Attribute("EPF Number Must be given.","0" ) ) ;
				ht_Errors.put(5082,new Attribute("New customer already WAPDA Employee.","0" ) ) ;
				ht_Errors.put(5083,new Attribute("Not an Active WAPDA Employee please Activate it.","0" ) ) ;
				ht_Errors.put(5084,new Attribute("This EPF No. is not available in EPF File","0" ) ) ;
				ht_Errors.put(5085,new Attribute("Remaining Installments are less than the instalments being withdrawn","0" ) ) ;
				ht_Errors.put(5086,new Attribute("Charged units must be non zero.","1" ) ) ;
				ht_Errors.put(5087,new Attribute("CP-52 can't be submitted, DCO for this Customer Already exists","1" ) ) ;
				ht_Errors.put(5088,new Attribute("CP-52 can't be submitted, MCO for this Customer is approved but not effected yet","1" ) ) ;
				ht_Errors.put(5089,new Attribute("Error","0" ) ) ;
				ht_Errors.put(5090,new Attribute("Error","0" ) ) ;
				ht_Errors.put(5091,new Attribute("Error","0" ) ) ;
				ht_Errors.put(5092,new Attribute("Meter Status is Locked","1" ) ) ;
				ht_Errors.put(5093,new Attribute("The Record cannot be Approved !","1" ) ) ;
				ht_Errors.put(5094,new Attribute("Not an Active customer please Activate it.","0" ) ) ;
				ht_Errors.put(5095,new Attribute("For retired wapda employee PPO No must be Given.","0" ) ) ;
				ht_Errors.put(5096,new Attribute("Error","0" ) ) ;
				ht_Errors.put(5097,new Attribute("Error","0" ) ) ;
				ht_Errors.put(5098,new Attribute("PPO No must be unique in Master.","0" ) ) ;
				ht_Errors.put(5099,new Attribute("PPO Number can not changed.","0" ) ) ;
				ht_Errors.put(5100,new Attribute("PTV FEE IS NOT APPLICABLE FOR THIS TARIFF","0" ) ) ;
				ht_Errors.put(5101,new Attribute("ED Code of This Customer Must Be 1 or 0.","0" ) ) ;
				ht_Errors.put(5102,new Attribute("ED Code of Changing Customer Must Be 1 or 0.","0" ) ) ;
				ht_Errors.put(5103,new Attribute("One of the detection reason must be recorded.","1" ) ) ;
				ht_Errors.put(5104,new Attribute("Fist choractor of Adjustment Note no must be alphabet.","1" ) ) ;
				ht_Errors.put(5105,new Attribute("Adjustment date must be less then or equal of current date.","1" ) ) ;				
				ht_Errors.put(5106,new Attribute("Adjustment note number already allocated in this momth.","1" ) ) ;
				ht_Errors.put(5107,new Attribute("Adjustment note number should be provided.","1" ) ) ;
				ht_Errors.put(5108,new Attribute("This is not a Zero rated customer so ZRIR components should be zero (0) .","1" ) ) ;
				ht_Errors.put(5109,new Attribute("Export units are adjusting only in Category 'A' .","1" ) ) ;
				ht_Errors.put(5110,new Attribute("In Adjustment note number First charactor must be according to the category .","1" ) ) ;
				ht_Errors.put(5111,new Attribute("In Adjustment note number First charactor must be alphabet .","1" ) ) ;				
				ht_Errors.put(5112,new Attribute("Adjustment note number  must be of 4 charactor .","1" ) ) ;
				ht_Errors.put(5113,new Attribute("The system prohibits modifying the readings of a Defective meter .","1" ) ) ;
				
				ht_Errors.put(5500,new Attribute("Fixed/Min Charges must be Blank for tariff 01-02-04-07-08.","1" ) ) ;
				ht_Errors.put(5501,new Attribute("Adjusted ED must be non zero For ED Code 1 and 6.","0" ) ) ;
				ht_Errors.put(5502,new Attribute("Adjusted Income Tax is acceptable only for tariff(04-07-08-10-11-13-16-17-56-58) or ED Code 0-1 or SCC code 1106.","0" ) ) ;
				ht_Errors.put(5503,new Attribute("Adjusted GST is not acceptable for SCC 112.","0" ) ) ;
				ht_Errors.put(5504,new Attribute("At least one of Meter Rent, Service Rent, Fixed/Min Charges or LPS must be present.","0" ) ) ;
				ht_Errors.put(5505,new Attribute("No of Months must be less than 13.","1" ) ) ;
				ht_Errors.put(5506,new Attribute("Sign of Adjusted component and Adjusted Amount must be same.","1" ) ) ;
				ht_Errors.put(5507,new Attribute("To Be Charged MR should not be Empty!.","1" ) ) ;
				ht_Errors.put(5508,new Attribute("Total Adjusted amount must be non-zero!.","1" ) ) ;
				ht_Errors.put(5509,new Attribute("Variation Check voilated (50%)!.","1" ) ) ;
				ht_Errors.put(5510,new Attribute("Disconnected Customer can only be submitted with Type R!","1" ) ) ;
				ht_Errors.put(5511,new Attribute("Adjusted total as +ve figure for Perm. Disconnected Customer is not allowed, it should be in negative.","0" ) ) ;
				ht_Errors.put(5512,new Attribute("GST Subsidy Amount must be less than  16% of total Adjusted Amount.","0" ) ) ;
				ht_Errors.put(5513,new Attribute("Adjusted ED must be left Blank For ED Code 0 and 5.","0" ) ) ;
				ht_Errors.put(5514,new Attribute("Adjusted Seasonal Charges should be 25% of (Variable Charges + Fix Charges + LPF-Penalty).","0" ) ) ;
				ht_Errors.put(5515,new Attribute("Adjusted Seasonal Charges should be non Zero for seasonal code.","0" ) ) ;
				ht_Errors.put(5516,new Attribute("Adjusted LPF Penalty is not acceptable for General Consumers.","0" ) ) ;
				ht_Errors.put(5517,new Attribute("Adjusted Variable Charges should be non Zero.","0" ) ) ;
				ht_Errors.put(5518,new Attribute("Adjusted Seasonal Charges should be left Blank.","0" ) ) ;
				ht_Errors.put(5519,new Attribute("Adjusted GST is not acceptable against GST Exempted Ref. No.","0" ) ) ;
				ht_Errors.put(5520,new Attribute("Final Reading can not be less than Previous Reading when No. of months is 1.","0" ) ) ;
				ht_Errors.put(5521,new Attribute("Variation Check voilated (10%)!.","0" ) ) ;
				ht_Errors.put(5522,new Attribute("Adjusted Variable Charges should be non Zero.","1" ) ) ;
				ht_Errors.put(5523,new Attribute("CP-52 Transaction can not be processed for Batch 26 and 36 for Amount greater than 0","1" ) ) ;
				ht_Errors.put(5524,new Attribute("Customer Status is Disconnected  So You cann't Submit or Approve CP-52  ","1" ) ) ;
				ht_Errors.put(5525,new Attribute("Bill Installment Is Not Allowed For Private Agriculture Customers ","1" ) ) ;
				ht_Errors.put(5526,new Attribute("Withdraw Of Bill Installment Is Not Allowed For Private Agriculture Customers ","1" ) ) ;
				ht_Errors.put(5527,new Attribute("Down Payment Must Be Greater Than Or Equal To 1000 ","1" ) ) ;
				ht_Errors.put(5528,new Attribute("This Adjustment Can not Be Approved Because The Billing For This Batch Has Billed. Please Approve This Adjustment After Month End. ","1" ) ) ;
				ht_Errors.put(5529,new Attribute("Wapda Employee Free Supply Is Not Allowed For MDI Customer. ","1" ) ) ;
				ht_Errors.put(5530,new Attribute("PPO No And EPF NO Both Are Not Allowed. ","1" ) ) ;
				ht_Errors.put(5531,new Attribute("CP-52 can't be approved, MR is Finalized and reading is changed ","1" ) ) ;
				ht_Errors.put(5532,new Attribute("CP-52 of This Customer is Allready In Queue ","1" ) ) ;
				ht_Errors.put(5533,new Attribute("Bill Installment of This Customer is Allready In Queue ","1" ) ) ;
				ht_Errors.put(5534,new Attribute("For This User, Account Balance must be 1 to 10000 And Only 3 Equal Installment Allowed","1" ) ) ;
				ht_Errors.put(5535,new Attribute("For XEN User, Account Balance must be 1 to 25000 And Only 3 Equal Installment Allowed","1" ) ) ;
				ht_Errors.put(5536,new Attribute("For SE User, Account Balance must be 1 to 200000 And Only 4 Equal Installment Allowed","1" ) ) ;
				ht_Errors.put(5537,new Attribute("For CSD User, Account Balance must be 1 to 1000000 And Only 12 Equal Installment Allowed","1" ) ) ;
				ht_Errors.put(5538,new Attribute("Token Number Must be Given For Category A ","1" ) ) ;
				ht_Errors.put(5539,new Attribute("For SE/Manager User , Account Balance Should Be greater Than 25000 and Only 4 Installment are Allowed ","1" ) ) ;
				ht_Errors.put(5540,new Attribute("For This User, Re-Installment Are not Allowed","1" ) ) ;
				ht_Errors.put(5541,new Attribute("Acount Balance Of This Consumer is In Credit So Bill Installment are Not Allowed","1" ) ) ;
				ht_Errors.put(5542,new Attribute("Arear Of This Consumer is In Credit So Bill Installment are Not Allowed","1" ) ) ;
				ht_Errors.put(5543,new Attribute("Bill Installment Are Not Allowed Because This Customer has Availed Bill Installment in Last Three Month","1" ) ) ;
				ht_Errors.put(5544,new Attribute("You Have No Right For Bill Installment ","1" ) ) ;
				ht_Errors.put(5545,new Attribute(" PPO First 5 charactor must be according to the company Code (Name) ","1" ) ) ;
				ht_Errors.put(5546,new Attribute(" Invalid pension type enterd in PPO number","1" ) ) ;
				ht_Errors.put(5547,new Attribute("Fist charactor in EPF must be 2 against (Normal contract Employee) ","1" ) ) ;
				ht_Errors.put(5548,new Attribute("2nd and 3rd charactor in EPF must be 11 against (Normal Employee) and (Generation Employee) ","1" )) ;
				ht_Errors.put(5549,new Attribute("company code must be selected againt ( Normal contract Employee ","1" )) ;
				ht_Errors.put(5550,new Attribute("2nd and 3rd charactor in EPF must be equal of  company code (Normal contract Employee)","1" )) ;
				ht_Errors.put(5551,new Attribute("Company Code must be selected ","1" )) ;
				ht_Errors.put(5552,new Attribute(" Wrong units charged (kwh) entered ","1" )) ;
				ht_Errors.put(5553,new Attribute(" Wrong units charged (kvarh) entered ","1" )) ;
				ht_Errors.put(5554,new Attribute(" Wrong units charged (MDI) entered ","1" )) ;
				ht_Errors.put(5555,new Attribute(" With Employee code 3,4 EPF OR PPO Must be provided ","1" )) ;
				ht_Errors.put(5556,new Attribute(" Advance Income tax is 0 in customer account so you can't Adjust against this customer ","1" )) ;
				ht_Errors.put(5557,new Attribute(" Adjust Advance Income tax must be equal to billed Advance Income Tax  ","1" )) ;
				ht_Errors.put(5558,new Attribute("This cusotmer is not Filer so you can't adjust Advance Income tax for this customer ","1" )) ;
				ht_Errors.put(5559,new Attribute("Occupant NIC of this customer attached with more then 5 consumers so you can't adjust Advance Income tax for this customer ","1" )) ;
				ht_Errors.put(5560,new Attribute("UMPL not allow for this tariff ","1" )) ;
				ht_Errors.put(5561,new Attribute("UMPL Adjust only for category A ","1" )) ;
				ht_Errors.put(5562,new Attribute("This user can not install more then 50000 amount ","1" )) ;
				ht_Errors.put(5563,new Attribute("Extended Date Must be less than or Equal to (Due date+3 Working Days) for this user. ","1" )) ;
				ht_Errors.put(5564,new Attribute("No of installment not be more then 3 for this user. ","1" )) ;				
				ht_Errors.put(5565,new Attribute("Invalid Transaction ID INVALID","1" )) ;
				ht_Errors.put(5566,new Attribute("Invalid Transaction Status.","1" )) ;
				ht_Errors.put(5567,new Attribute("Customer Account Unpaiddebt Already Exists.","1" )) ;
				ht_Errors.put(5568,new Attribute("Customer Total Balance Is Less Than Down Payment.","1" )) ;
				ht_Errors.put(5569,new Attribute("Customer Arrear Is Less Than Down Payment.","1" )) ;
				ht_Errors.put(5570,new Attribute("Customer Balances Changed.","1" )) ;
				ht_Errors.put(5571,new Attribute("Customer Arrear Is Less Than Down Payment.","1" )) ;
				ht_Errors.put(5572,new Attribute("Billing of this customer is under process so wait for bill posting of this cusotmer. ","1" ) ) ;
				ht_Errors.put(5573,new Attribute("CP-52 In Queue for Month End so installments not possible . ","1" ) ) ;
				ht_Errors.put(5574,new Attribute("Reading changed due to billing, Reject this transaction and Resubmit. ","1" ) ) ;
				
				ht_Errors.put(5575,new Attribute("Employees in Grade 17 and above are not eligible for free Supply. ","1" ) ) ;
				ht_Errors.put(5576,new Attribute("The customer has pending installments, hence you cannot make any additional installments.  ","1" ) ) ;
				ht_Errors.put(5577,new Attribute("FPA is missing in this transaction, so please recalculate the transaction as the FPA rate was provided after your initial calculation ","1" ) ) ;
				ht_Errors.put(5578,new Attribute("LPS not be Less then closing LPS","1" ) ) ;
				ht_Errors.put(5579,new Attribute("This user cannot install an amount exceeding 200000. ","1" )) ;
				ht_Errors.put(5580,new Attribute("The Transaction status is invalid. Please try again. ","1" )) ;
				ht_Errors.put(5581,new Attribute("Please verify and recalculate, as the units adjustment calculation appears to be incorrect. ","1" )) ;
				ht_Errors.put(5582,new Attribute("Please review the transaction as the adjusted units are not displaying correctly. ","1" )) ;
				ht_Errors.put(5583,new Attribute("This transaction is not allowed for this customer in the current month because changes are in progress. ","1" )) ;
				ht_Errors.put(5584,new Attribute("One of peak or off peak must be change . ","1" )) ;
				ht_Errors.put(5585,new Attribute("You are not allowed to post this transaction. ","1" )) ;
				ht_Errors.put(5586,new Attribute("The transaction is currently not allowed because CP-52 is in progress. ","1" )) ;
				ht_Errors.put(5587,new Attribute("The transaction already in queue. ","1" )) ;
				ht_Errors.put(5587,new Attribute("The transaction allow for category B only. ","1" )) ;
				
				
				
				
				/* Rehan's 5000 to 5999 */
				//****** ZZZ 002 end
		}catch(Exception e)
		{
			e.printStackTrace();
			return false;
		}
		return true;
	}
}
