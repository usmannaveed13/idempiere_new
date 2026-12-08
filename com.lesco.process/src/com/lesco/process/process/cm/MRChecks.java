package com.lesco.process.process.cm;
import org.compiere.process.*;
import org.compiere.util.*;
import java.sql.*;

import java.util.*;




public class MRChecks
{
	int m_int_prv_status, m_int_curr_status,m_int_prs_mr,m_int_prv_mr,m_int_range,m_int_adv_units,m_int_tarif,m_int_custID, m_int_corrMonthUnits, m_int_DOCID, m_int_prvMonthUnits;
	int m_int_setno, m_int_CustomerStatus,m_int_isWapdaEmployee;
	float m_flt_MF;
	//for old meter replacement case.

	cls_OutCome m_cls_OutCome=new cls_OutCome();
	pbl_cls_CMDocument m_doc_userData;
	cls_MeterReplacementData m_obj_MeterReplacementData;

	TBL_MRCHECKS obj_cls_TBL_MRCHECKS ;

	TBL_MRCHECKERRORS obj_cls_TBL_MRCHECKERRORS ;

	TBL_MD_ERRORS obj_cls_TBL_MD_ERRORS ;


public MRChecks(int p_int_prv_status, int p_int_curr_status,int p_int_prs_mr,int p_int_prv_mr,int p_int_range,int p_int_adv_units,float p_flt_MF, int p_int_tarif, int p_int_custID, int p_int_corrMonthUnits, int p_int_setno, int p_int_DOCID)
{
	m_int_setno = p_int_setno;
	m_int_corrMonthUnits = p_int_corrMonthUnits;
	m_int_prv_status=p_int_prv_status;
	m_int_curr_status=p_int_curr_status;
	m_int_prs_mr=p_int_prs_mr;
	m_int_prv_mr=p_int_prv_mr;
	m_int_range=p_int_range;
	m_int_adv_units=p_int_adv_units;
	m_flt_MF = p_flt_MF;
	m_int_tarif=p_int_tarif;
	m_int_custID=p_int_custID;
	m_doc_userData= new pbl_cls_CMDocument();
	m_int_DOCID= p_int_DOCID;


	 obj_cls_TBL_MRCHECKS = new TBL_MRCHECKS();


	 obj_cls_TBL_MD_ERRORS = new TBL_MD_ERRORS();


	 obj_cls_TBL_MRCHECKERRORS = new TBL_MRCHECKERRORS();



}

public MRChecks(int p_int_prv_status, int p_int_curr_status,int p_int_prs_mr,int p_int_prv_mr,int p_int_range,int p_int_adv_units,float p_flt_MF, int p_int_tarif, int p_int_custID, int p_int_corrMonthUnits, int p_int_setno, int p_int_DOCID,int p_int_prvMonthUnits, int p_int_CustomerStatus)
{
	m_int_setno = p_int_setno;
	m_int_corrMonthUnits = p_int_corrMonthUnits;
	m_int_prv_status=p_int_prv_status;
	m_int_curr_status=p_int_curr_status;
	m_int_prs_mr=p_int_prs_mr;
	m_int_prv_mr=p_int_prv_mr;
	m_int_range=p_int_range;
	m_int_adv_units=p_int_adv_units;
	m_flt_MF = p_flt_MF;
	m_int_tarif=p_int_tarif;
	m_int_custID=p_int_custID;
	m_doc_userData= new pbl_cls_CMDocument();
	m_int_DOCID= p_int_DOCID;
	m_int_prvMonthUnits = p_int_prvMonthUnits;
	m_int_CustomerStatus = p_int_CustomerStatus;


	 obj_cls_TBL_MRCHECKS = new TBL_MRCHECKS();


	 obj_cls_TBL_MD_ERRORS = new TBL_MD_ERRORS();


	 obj_cls_TBL_MRCHECKERRORS = new TBL_MRCHECKERRORS();



}

public MRChecks(int p_int_prv_status, int p_int_curr_status,int p_int_prs_mr,int p_int_prv_mr,int p_int_range,int p_int_adv_units,float p_flt_MF, int p_int_tarif, int p_int_custID, int p_int_corrMonthUnits, int p_int_setno, int p_int_DOCID,int p_int_prvMonthUnits, int p_int_CustomerStatus,int p_int_isWapdaEmplyee)
{
	m_int_setno = p_int_setno;
	m_int_corrMonthUnits = p_int_corrMonthUnits;
	m_int_prv_status=p_int_prv_status;
	m_int_curr_status=p_int_curr_status;
	m_int_prs_mr=p_int_prs_mr;
	m_int_prv_mr=p_int_prv_mr;
	m_int_range=p_int_range;
	m_int_adv_units=p_int_adv_units;
	m_flt_MF = p_flt_MF;
	m_int_tarif=p_int_tarif;
	m_int_custID=p_int_custID;
	m_doc_userData= new pbl_cls_CMDocument();
	m_int_DOCID= p_int_DOCID;
	m_int_prvMonthUnits = p_int_prvMonthUnits;
	m_int_CustomerStatus = p_int_CustomerStatus;
	m_int_isWapdaEmployee = p_int_isWapdaEmplyee;


	 obj_cls_TBL_MRCHECKS = new TBL_MRCHECKS();


	 obj_cls_TBL_MD_ERRORS = new TBL_MD_ERRORS();


	 obj_cls_TBL_MRCHECKERRORS = new TBL_MRCHECKERRORS();



}


private void prv_vid_HighLowLimitCheck()
{
	System.out.println("******** in start of prv_vid_HighLowLimitCheck()"+ m_int_CustomerStatus);

	if (m_int_CustomerStatus != 1)
		return;
	int int_unitstobebilled = m_cls_OutCome.pbl_int_getUnitsToBeBilled();
	long lng_hLimit=0;
	long lng_lLimit=0;

	System.out.println("******************** ======== *************** int_unitstobebilled = "+ int_unitstobebilled);
	System.out.println("******************** ======== *************** m_int_prvMonthUnits = "+ m_int_prvMonthUnits);
	System.out.println("******************** ======== *************** m_int_corrMonthUnits = "+ m_int_corrMonthUnits);
	System.out.println("******************** ======== *************** m_int_prv_mr = "+ m_int_prv_mr);
	System.out.println("******************** ======== *************** m_int_prs_mr = "+ m_int_prs_mr);
	System.out.println("******************** ======== *************** m_int_isWapdaEmployee = "+ m_int_isWapdaEmployee);
	System.out.println("******************** ======== *************** m_int_tarif = "+ m_int_tarif);

	if(m_int_prv_mr == m_int_prs_mr)
		return;

	if(m_int_isWapdaEmployee == 1)
		return;

	if(m_int_tarif== 1 && int_unitstobebilled <= 100)
		return;

	System.out.println("******** Going to be caclulate Hi limit / Low Limit  ");
//	IF W-KWH-LM-CONS > W-KWH-LY-CONS
//                COMPUTE W-KWH-HI-LIMIT = W-KWH-LM-CONS * 1.70
//                COMPUTE W-KWH-LO-LIMIT = W-KWH-LY-CONS *  .70
//    ELSE
//                COMPUTE W-KWH-HI-LIMIT = W-KWH-LY-CONS * 1.70
//                COMPUTE W-KWH-LO-LIMIT = W-KWH-LM-CONS *  .70.



	if (m_int_prvMonthUnits > m_int_corrMonthUnits)
	{
		lng_hLimit = Math.round(m_int_prvMonthUnits  * 1.7);
		lng_lLimit = Math.round(m_int_corrMonthUnits * 0.7);
	}
	else
	{
		lng_hLimit = Math.round(m_int_corrMonthUnits * 1.7);
		lng_lLimit = Math.round(m_int_prvMonthUnits  * 0.7);
	}

	if (int_unitstobebilled > lng_hLimit)
	{
		m_cls_OutCome.pbl_vid_setError(3050);
	}

	if (int_unitstobebilled < lng_lLimit)
	{
		m_cls_OutCome.pbl_vid_setError(3051);
	}


		System.out.println("******************** ======== *************** int_unitstobebilled = "+ int_unitstobebilled);
		System.out.println("******************** ======== *************** lng_hLimit = "+ lng_hLimit);
		System.out.println("******************** ======== *************** lng_lLimit = "+ lng_lLimit);
		System.out.println("******************** ======== *************** m_int_prvMonthUnits = "+ m_int_prvMonthUnits);
		System.out.println("******************** ======== *************** m_int_corrMonthUnits = "+ m_int_corrMonthUnits);


//	if (m_int_custID == 4590)
//	{
//	}

}
private int prv_int_maxOfRange()
{
	int int_max=1;
	for (int i=0; i<m_int_range; i++)
		int_max *= 10;
	return 	int_max;

}//end of prv_int_maxOfRange()

public cls_OutCome pbl_cls_OC_performMRChecks()
{
	if(m_int_curr_status == 9 || m_int_CustomerStatus == 2)
	{
		m_cls_OutCome.pbl_vid_setUnitsToBeBilled(0);
    	return m_cls_OutCome;
	}

	if (m_int_prs_mr == -1 && m_int_adv_units == -1 && m_int_curr_status == 0)
	{
		m_cls_OutCome.pbl_vid_setUnitsToBeBilled(0);
		m_cls_OutCome.pbl_vid_setError(3549);
			return m_cls_OutCome;
	}

	String str_query;
	System.out.println("***** Meter Status = "+ m_int_curr_status);
	if (m_int_curr_status==1 || m_int_curr_status==2)
	{
		System.out.println("***** Meter Status = "+ m_int_curr_status+ " and in if portion ");
		m_obj_MeterReplacementData= new cls_MeterReplacementData(m_int_custID,m_int_setno,1,m_int_DOCID);

		if (!m_obj_MeterReplacementData.pbl_bln_isMCODataExist())
		{
			m_cls_OutCome.pbl_vid_setError(3048);
			return m_cls_OutCome;

		}
		m_int_prv_mr = (int) m_obj_MeterReplacementData.pbl_flt_getInitialMR();
		m_flt_MF = m_obj_MeterReplacementData.pbl_flt_getInitialfMF();
		//m_int_adv_units = (int) m_obj_MeterReplacementData.pbl_flt_getUnitsAdvanced();
	}
	else
	{
		System.out.println("***** Meter Status = "+ m_int_curr_status+ " and in else portion ");
		m_obj_MeterReplacementData= new cls_MeterReplacementData(m_int_custID,m_int_setno,1,m_int_DOCID);
		if (m_obj_MeterReplacementData.pbl_bln_isMCOExist())
		{
			m_cls_OutCome.pbl_vid_setError(3047);
			return m_cls_OutCome;

		}
	}

	String str_cal_error=obj_cls_TBL_MRCHECKS.getCal_Error(m_int_prv_status, m_int_curr_status, prv_int_isPrsReadingGiven(), prv_int_isAdvUnitsGiven(), prv_int_isPrsReadingGreaterThanPrv());

	System.out.println("Perform Cal/Error = "+str_cal_error);

	if (str_cal_error.equalsIgnoreCase("E13"))
		str_cal_error="E1";
	else if (str_cal_error.equalsIgnoreCase("E123"))
		str_cal_error="E12";





	if (str_cal_error.equalsIgnoreCase("NA"))
	{
		m_cls_OutCome.pbl_vid_setError(3007);
		return m_cls_OutCome;

	}

	else if (str_cal_error.equalsIgnoreCase("C30") )
	{
		//C0
		if(prv_int_isPrsReadingGreaterThanZero()==0 || prv_int_isPrsReadingInRange()==0)
			return m_cls_OutCome;

		m_cls_OutCome.pbl_vid_setUnitsToBeBilled((int)Math.round((m_int_prs_mr-m_int_prv_mr)*m_flt_MF));
		//C1
//System.out.println(m_cls_OutCome.toString());
		if(prv_int_isAdvanceUnitsEqualsCalUnits()==0)
		{

			System.out.println("Units advance not equal to the units to be billed.");
		}
//System.out.println(m_cls_OutCome.toString());
		if(prv_int_isHeavyBill()==1)
		{
			System.out.println("Heavy bill.");
		}
		prv_vid_waring();

		return m_cls_OutCome;

	}
	else if (str_cal_error.equalsIgnoreCase("C50"))
	{
		//C0
		if(prv_int_isPrsReadingGreaterThanZero()==0 || prv_int_isPrsReadingInRange()==0)
			return m_cls_OutCome;

		m_cls_OutCome.pbl_vid_setUnitsToBeBilled((int)Math.round((m_int_prs_mr-m_int_prv_mr)*m_flt_MF));

		//C2
		if(prv_int_isHeavyBill()==1)
		{
			System.out.println("Heavy bill.");
		}
		//C3
		prv_vid_AdvUnitsShouldBeGiven();
		prv_vid_waring();
		return m_cls_OutCome;

	}
	else if (str_cal_error.equalsIgnoreCase("C31"))
	{
		//C0
		if(prv_int_isPrsReadingGreaterThanZero()==0 || prv_int_isPrsReadingInRange()==0)
			return m_cls_OutCome;

		m_cls_OutCome.pbl_vid_setUnitsToBeBilled((int)Math.round((prv_int_maxOfRange()  + m_int_prs_mr - m_int_prv_mr)*m_flt_MF));

		//C1
		if(prv_int_isAdvanceUnitsEqualsCalUnits()==0)
		{
			System.out.println("Units advance not equal to the units to be billed.");
		}
		if(prv_int_isHeavyBill()==1)
		{
			System.out.println("Heavy bill.");
		}
		prv_vid_waring();
		return m_cls_OutCome;


	}
	else if (str_cal_error.equalsIgnoreCase("C32"))
	{
		//C0
		if(prv_int_isPrsReadingGreaterThanZero()==0 || prv_int_isPrsReadingInRange()==0)

			return m_cls_OutCome;
		m_cls_OutCome.pbl_vid_setUnitsToBeBilled((int)Math.round((prv_int_maxOfRange()  + m_int_prs_mr - m_int_prv_mr)*m_flt_MF));

		//C1
		if(prv_int_isAdvanceUnitsEqualsCalUnits()==0)
		{
			System.out.println("Units advance not equal to the units to be billed.");
		}
		if(prv_int_isHeavyBill()==1)
		{
			System.out.println("Heavy bill.");
		}
		prv_vid_waring();
		return m_cls_OutCome;


	}
	else if (str_cal_error.equalsIgnoreCase("C52"))
	{
		//C0
		if(prv_int_isPrsReadingGreaterThanZero()==0 || prv_int_isPrsReadingInRange()==0)
			return m_cls_OutCome;

		m_cls_OutCome.pbl_vid_setUnitsToBeBilled((int)Math.round((prv_int_maxOfRange()  + m_int_prs_mr - m_int_prv_mr)*m_flt_MF));

		//C2
		if(prv_int_isHeavyBill()==1)
		{
			System.out.println("Heavy bill.");
		}
		//C3
		prv_vid_AdvUnitsShouldBeGiven();
		prv_vid_waring();
		return m_cls_OutCome;

	}
	else if (str_cal_error.equalsIgnoreCase("C33"))
	{

		//C0
		if(prv_int_isPrsReadingGreaterThanZero()==0 || prv_int_isPrsReadingInRange()==0)
			return m_cls_OutCome;

		if (!m_obj_MeterReplacementData.pbl_bln_isMCODataExist())
		{
			m_cls_OutCome.pbl_vid_setError(3044);
			return m_cls_OutCome;
		}

		m_cls_OutCome.pbl_vid_setUnitsToBeBilled(m_obj_MeterReplacementData.pbl_int_getU2BB() + (int)Math.ceil((m_int_prs_mr-(int)m_obj_MeterReplacementData.pbl_flt_getInitialMR())*m_obj_MeterReplacementData.pbl_flt_getInitialfMF() ));
	//	m_cls_OutCome.pbl_vid_setCalOnServer(true);
		//C1
		if(prv_int_isAdvanceUnitsEqualsCalUnits()==0)
		{
			System.out.println("Units advance not equal to the units to be billed.");
		}
		if(prv_int_isHeavyBill()==1)
		{
			System.out.println("Heavy bill.");
		}
		prv_vid_waring();
		return m_cls_OutCome;


	}
	else if (str_cal_error.equalsIgnoreCase("C53"))
	{

		//C0
		if(prv_int_isPrsReadingGreaterThanZero()==0 || prv_int_isPrsReadingInRange()==0)
			return m_cls_OutCome;

		if (!m_obj_MeterReplacementData.pbl_bln_isMCODataExist())
		{
			m_cls_OutCome.pbl_vid_setError(3044);
			return m_cls_OutCome;
		}

		m_cls_OutCome.pbl_vid_setUnitsToBeBilled(m_obj_MeterReplacementData.pbl_int_getU2BB() + (int)Math.round((m_int_prs_mr-(int)m_obj_MeterReplacementData.pbl_flt_getInitialMR())*m_obj_MeterReplacementData.pbl_flt_getInitialfMF() ));

		//m_cls_OutCome.pbl_vid_setUnitsToBeBilled((int)Math.ceil((m_obj_MeterReplacementData.pbl_int_getFinalMR()-m_obj_MeterReplacementData.pbl_int_getPrevMR())*m_obj_MeterReplacementData.pbl_flt_getOldMF()) + (int)Math.ceil((m_int_prs_mr-m_int_prv_mr)*m_flt_MF));
	//	m_cls_OutCome.pbl_vid_setCalOnServer(true);
		//C2
		if(prv_int_isHeavyBill()==1)
		{
			System.out.println("Heavy bill.");
		}
		//C3
		prv_vid_AdvUnitsShouldBeGiven();
		prv_vid_waring();
		return m_cls_OutCome;

	}
	else if (str_cal_error.equalsIgnoreCase("C34"))
	{


		//C0
		if(prv_int_isPrsReadingGreaterThanZero()==0 || prv_int_isPrsReadingInRange()==0)
			return m_cls_OutCome;

		if (!m_obj_MeterReplacementData.pbl_bln_isMCODataExist())
		{
			m_cls_OutCome.pbl_vid_setError(3044);
			return m_cls_OutCome;
		}

		m_cls_OutCome.pbl_vid_setUnitsToBeBilled(m_obj_MeterReplacementData.pbl_int_getU2BB() + (int)Math.round(((prv_int_maxOfRange() + m_int_prs_mr) - (int)m_obj_MeterReplacementData.pbl_flt_getInitialMR())*m_obj_MeterReplacementData.pbl_flt_getInitialfMF() ));
		//m_cls_OutCome.pbl_vid_setUnitsToBeBilled((int)Math.ceil((m_obj_MeterReplacementData.pbl_int_getFinalMR()-m_obj_MeterReplacementData.pbl_int_getPrevMR())*m_obj_MeterReplacementData.pbl_flt_getOldMF()) + (int)Math.ceil((prv_int_maxOfRange() + m_int_prs_mr - m_int_prv_mr)*m_flt_MF));

		if(prv_int_isAdvanceUnitsEqualsCalUnits()==0)
		{
			System.out.println("Units advance not equal to the units to be billed.");
		}
		if(prv_int_isHeavyBill()==1)
		{
			System.out.println("Heavy bill.");
		}
		prv_vid_waring();
		return m_cls_OutCome;


	}
	else if (str_cal_error.equalsIgnoreCase("C54"))
	{

		//C0
		if(prv_int_isPrsReadingGreaterThanZero()==0 || prv_int_isPrsReadingInRange()==0)
			return m_cls_OutCome;

		if (!m_obj_MeterReplacementData.pbl_bln_isMCODataExist())
		{
			m_cls_OutCome.pbl_vid_setError(3044);
			return m_cls_OutCome;
		}

		m_cls_OutCome.pbl_vid_setUnitsToBeBilled(m_obj_MeterReplacementData.pbl_int_getU2BB() + (int)Math.round(((prv_int_maxOfRange() + m_int_prs_mr) - (int) m_obj_MeterReplacementData.pbl_flt_getInitialMR())*m_obj_MeterReplacementData.pbl_flt_getInitialfMF() ));
		//m_cls_OutCome.pbl_vid_setUnitsToBeBilled((int)Math.ceil((m_obj_MeterReplacementData.pbl_int_getFinalMR()-m_obj_MeterReplacementData.pbl_int_getPrevMR())*m_obj_MeterReplacementData.pbl_flt_getOldMF()) + (int)Math.ceil((prv_int_maxOfRange() + m_int_prs_mr - m_int_prv_mr)*m_flt_MF));
	//	m_cls_OutCome.pbl_vid_setCalOnServer(true);
		//C2
		if(prv_int_isHeavyBill()==1)
		{
			System.out.println("Heavy bill.");
		}
		//C3
		prv_vid_AdvUnitsShouldBeGiven();
		prv_vid_waring();
		return m_cls_OutCome;

	}



	else if (str_cal_error.equalsIgnoreCase("C39"))
	{
		double dbl_avgUnits = 0 ;
		//String str_query;
		str_query = " select trunc(avg(umrmd_unitstobebilled)) "+ //* (case when (sum(case when NVL(UMRMD_CONSUMPTIONCODE,0) = 1 then NVL(UMRMD_CONSUMPTIONCODE,0) else 0 END)) = 11 then -1 else 1 end)) counter  "+
					" from TBL_MRDETAIL inner join TBL_DOC_INDEX "+
					" on umrd_doc_id_ref = doc_id "+
					" inner join TBL_MD_BILLINGCYCLES "+
					" on doc_billcyc_id_ref = billcyc_id "+
					" inner join TBL_MRMETERDETAIL "+
					" on umrmd_umrd_id_ref = umrd_id "+
					" where doc_doct_id_ref in (4,105) and doc_currentversion = umrd_version and  umrd_cust_id_ref = "+m_int_custID+" "+
					" and umrmd_setno = "+m_int_setno +" "+
					" and UMRMD_METERCATEGORY = 1 AND umrmd_unitstobebilled > 0 AND NVL(UMRMD_CONSUMPTIONCODE,0) <> 4 "+
					" AND NVL(UMRMD_CONSUMPTIONCODE,0) <> (CASE WHEN NVL(UMRMD_CONSUMPTIONCODE,0) = 6 AND BILLCYC_ID = (select billcyc_id-1 FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1) THEN -1 ELSE 6 END) "+
					" and to_char (billcyc_month,'yyyymmdd') > to_char((select min (ADD_MONTHS (billcyc_month,-12)) as correspondingmonth from TBL_MD_BILLINGCYCLES inner join TBL_DOC_INDEX on billcyc_id = doc_billcyc_id_ref where billcyc_iscurrent in (1,2) and doc_id = "+ m_int_DOCID +" ),'yyyymmdd') "+
					" and to_char (billcyc_month,'yyyymmdd') < to_char ((select min(billcyc_month) as CurrentMonth from TBL_MD_BILLINGCYCLES inner join TBL_DOC_INDEX on billcyc_id = doc_billcyc_id_ref where billcyc_iscurrent in (1,2) and doc_id = "+ m_int_DOCID +" ) ,'yyyymmdd') "+
					" and billcyc_id >= nvl((select max(billcyc_id)  "+
					" from TBL_MRDETAIL inner join TBL_DOC_INDEX "+
					" on umrd_doc_id_ref = doc_id "+
					" inner join TBL_MD_BILLINGCYCLES "+
					" on doc_billcyc_id_ref = billcyc_id "+
					" inner join TBL_MRMETERDETAIL "+
					" on umrmd_umrd_id_ref = umrd_id "+
					" where doc_doct_id_ref in (4,105) and doc_currentversion = umrd_version and  umrd_cust_id_ref = "+m_int_custID+" "+
					" and umrmd_setno = "+m_int_setno +" "+
					" and UMRMD_METERCATEGORY = 1 AND umrmd_unitstobebilled > 0 AND NVL(UMRMD_CONSUMPTIONCODE,0) = 6 "+
					" and to_char (billcyc_month,'yyyymmdd') > to_char((select min (ADD_MONTHS (billcyc_month,-12)) as correspondingmonth from TBL_MD_BILLINGCYCLES inner join TBL_DOC_INDEX on billcyc_id = doc_billcyc_id_ref where billcyc_iscurrent in (1,2) and doc_id = "+ m_int_DOCID +" ),'yyyymmdd') "+
					" and to_char (billcyc_month,'yyyymmdd') < to_char ((select min(billcyc_month) as CurrentMonth from TBL_MD_BILLINGCYCLES inner join TBL_DOC_INDEX on billcyc_id = doc_billcyc_id_ref where billcyc_iscurrent in (1,2) and doc_id = "+ m_int_DOCID +" ) ,'yyyymmdd') ),(select billcyc_id-13 FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1))";


		m_doc_userData.prt_vid_setQuery(str_query);

		try
		{
			 str_query = m_doc_userData.pbl_bln_executeQuery(1);
			 if ( ! (str_query == null || str_query.equalsIgnoreCase("")))
			 	dbl_avgUnits = Double.parseDouble(str_query);
		}
		catch(Exception e)
		{

		}


		long int_avgUnits = 0;
		int_avgUnits = Math.round(dbl_avgUnits);

		System.out.println("************************************************************* ");
		System.out.println("int_avgUnits = "+ int_avgUnits);
		System.out.println("************************************************************* ");
		System.out.println("int_correspondingMonthUnits = "+ m_int_corrMonthUnits);
		if (m_int_corrMonthUnits == 0 && int_avgUnits == 0)
		{
			//= ?
			m_cls_OutCome.pbl_vid_setUnitsToBeBilled(0);
		}
		else if (int_avgUnits < 0 )
		{
				m_cls_OutCome.pbl_vid_setUnitsToBeBilled((int)(int_avgUnits * -1));
				m_cls_OutCome.pbl_vid_setError(3043);
		}
		else if (m_int_corrMonthUnits >= int_avgUnits )
		{
			m_cls_OutCome.pbl_vid_setUnitsToBeBilled(m_int_corrMonthUnits);
			m_cls_OutCome.pbl_vid_setError(3042);
		}
		else if (m_int_corrMonthUnits < int_avgUnits )
		{
			m_cls_OutCome.pbl_vid_setUnitsToBeBilled((int)int_avgUnits);
			m_cls_OutCome.pbl_vid_setError(3043);
		}
	//	m_cls_OutCome.pbl_vid_setCalOnServer(true);
			//C2
		if(prv_int_isHeavyBill()==1)
		{
			System.out.println("Heavy bill.");
		}
		prv_vid_waring();
		return m_cls_OutCome;
	}

	else if (!str_cal_error.equalsIgnoreCase("NA") && str_cal_error.charAt(0) != 'C')
	{
		int int_errorcode=0;
		for (int i=0; i<str_cal_error.length();i++)
		{
			if(str_cal_error.charAt(i)=='E' || str_cal_error.charAt(i)=='e')
				continue;

			int_errorcode *=10;
			if (str_cal_error.charAt(i)=='1')
			{
				//m_doc_userData.prt_vid_setQuery("select TBL_MRERRORS_ID from tbl_mrcheckerrors where col1 = " + prv_int_isPrsReadingGiven());
				//int_errorcode += Integer.parseInt(m_doc_userData.pbl_bln_executeQuery(1));
				int_errorcode += obj_cls_TBL_MRCHECKERRORS.getCol1(prv_int_isPrsReadingGiven());
			}
			else if (str_cal_error.charAt(i)=='2')

			{
				//m_doc_userData.prt_vid_setQuery("select TBL_MRERRORS_ID from tbl_mrcheckerrors where col2 = " + prv_int_isAdvUnitsGiven());
				//int_errorcode += Integer.parseInt(m_doc_userData.pbl_bln_executeQuery(1));
				int_errorcode += obj_cls_TBL_MRCHECKERRORS.getCol2(prv_int_isAdvUnitsGiven());
			}


			else if (str_cal_error.charAt(i)=='3')
			{
				//m_doc_userData.prt_vid_setQuery("select TBL_MRERRORS_ID from tbl_mrcheckerrors where col3 = " + prv_int_isPrsReadingGreaterThanPrv());
				//int_errorcode += Integer.parseInt(m_doc_userData.pbl_bln_executeQuery(1));
				int_errorcode += obj_cls_TBL_MRCHECKERRORS.getCol3(prv_int_isPrsReadingGreaterThanPrv());
			}
		}//end of for loop
		System.out.println("Error code *************"+int_errorcode+"***********");
		if(int_errorcode > 0 )
		{
		//	str_query="select err_id from tbl_md_errors where err_code="+ (int_errorcode + 3000);
		//	m_doc_userData.prt_vid_setQuery(str_query);
		//	m_cls_OutCome.pbl_vid_setError(Integer.parseInt(m_doc_userData.pbl_bln_executeQuery(1)));
			m_cls_OutCome.pbl_vid_setError(3000 + int_errorcode);
			return m_cls_OutCome;
		}
	}

// Updated 15-03-3009

	if ( m_int_prs_mr >= 0 && m_int_prv_mr >= 0 && m_int_prv_status == 0 && m_int_curr_status == 0)
    {
    	m_cls_OutCome.pbl_vid_setUnitsToBeBilled( (int) ((m_int_prs_mr-m_int_prv_mr)*m_flt_MF));
    }

// End 15-03-2009 Updated


return m_cls_OutCome;

}//end of prv_vid_performMRChecks

private int prv_int_isPrsReadingGiven()
{
	if (m_int_prs_mr != -1)
		return 1;
	else
	{
		return 0;
	}
}//end of prv_int_isPrsReadingGiven()

private void showReadingNotGiven()
{
/*		String str_query="select err_id from tbl_md_errors where err_code="+ (3000 + 1);
		m_doc_userData.prt_vid_setQuery(str_query);
		m_cls_OutCome.pbl_vid_setError(Integer.parseInt(m_doc_userData.pbl_bln_executeQuery(1)));
		*/
		m_cls_OutCome.pbl_vid_setError(3001);

}
private int prv_int_isPrsReadingGreaterThanZero()
{
	if (m_int_prs_mr > -1)
	{

		return 1;
	}
	else
	{
/*		String str_query="select err_id from tbl_md_errors where err_code="+ (3000 + 8);
		m_doc_userData.prt_vid_setQuery(str_query);
		m_cls_OutCome.pbl_vid_setError(Integer.parseInt(m_doc_userData.pbl_bln_executeQuery(1)));
*/
		m_cls_OutCome.pbl_vid_setError(3008);
		return 0;
	}
}//end of prv_int_isPrsReadingGiven()

private int prv_int_isAdvUnitsGiven()
{
	if (m_int_adv_units != -1)
		return 1;
	else
		return 0;
}//end of prv_int_isAdvUnitsGiven()

private void prv_vid_AdvUnitsShouldBeGiven()
{
/*	String str_query="select err_id from tbl_md_errors where err_code="+ (3000 + 5);
	m_doc_userData.prt_vid_setQuery(str_query);
	m_cls_OutCome.pbl_vid_setError(Integer.parseInt(m_doc_userData.pbl_bln_executeQuery(1)));
*/
	m_cls_OutCome.pbl_vid_setError(3004);

}//end of prv_int_isAdvUnitsGiven()
private int prv_int_isPrsReadingGreaterThanPrv()
{
/*	if (m_int_curr_status == 1 || m_int_curr_status == 2)
	{
		if (m_obj_MeterReplacementData.pbl_int_getInitialMR()=<m_int_prs_mr)
			return 1;
		else
			return 0;
	}
*/
	if (m_int_prs_mr >= m_int_prv_mr)
		return 1;
	else
		return 0;
}//end of prv_int_isAdvUnitsGiven()

private int prv_int_isPrsReadingInRange()
{
	int int_upperbound=1;
	for (int i=0; i<m_int_range; i++)
		int_upperbound *= 10;

	if (m_int_prs_mr> -1 && m_int_prs_mr<int_upperbound)
		return 1;
	else
	{
/*		String str_query="select err_id from tbl_md_errors where err_code="+ (3000 + 9);
		m_doc_userData.prt_vid_setQuery(str_query);
		m_cls_OutCome.pbl_vid_setError(Integer.parseInt(m_doc_userData.pbl_bln_executeQuery(1)));
*/
		m_cls_OutCome.pbl_vid_setError(3009);
		return 1;
	}
}//end of prv_int_isPrsReadingInRange()
private int prv_int_isAdvanceUnitsEqualsCalUnits()
{
	if (m_int_adv_units == m_cls_OutCome.pbl_int_getUnitsToBeBilled())
		return 1;
	else
	{
/*		String str_query="select err_id from tbl_md_errors where err_code="+ (10 + 3000);
		m_doc_userData.prt_vid_setQuery(str_query);
		m_cls_OutCome.pbl_vid_setError(Integer.parseInt(m_doc_userData.pbl_bln_executeQuery(1)));
*/
		m_cls_OutCome.pbl_vid_setError(3010);

		return 0;
	}
}//end of prv_int_isAdvanceUnitsEqualsCalUnits()

private void prv_vid_waring()
{
	if (m_int_prs_mr == m_int_prv_mr)
	{
		m_cls_OutCome.pbl_vid_setError(3041);
	}
	if (m_int_adv_units<0 && m_int_adv_units!=-1 )
	{
		m_cls_OutCome.pbl_vid_setError(3040);
	}
	System.out.println("******** before prv_vid_HighLowLimitCheck()");
	prv_vid_HighLowLimitCheck();

}
private int prv_int_isHeavyBill()
{
	String str_query;
	if(true)
		return 0;

	if (m_int_tarif == 1 && m_cls_OutCome.pbl_int_getUnitsToBeBilled() > 1000)
	{
		m_cls_OutCome.pbl_vid_setError(3011);
		return 1;
	}
	else if (m_int_tarif == 4 && m_cls_OutCome.pbl_int_getUnitsToBeBilled() > 2000)
	{
		m_cls_OutCome.pbl_vid_setError(3011);
		return 1;
	}

	else if (m_cls_OutCome.pbl_int_getUnitsToBeBilled() > 4000)
	{
		m_cls_OutCome.pbl_vid_setError(3011);
		return 1;
	}
	else return 0;

}//end of prv_int_isAdvanceUnitsEqualsCalUnits()


}//end of class MRChecks


