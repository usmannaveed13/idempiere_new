package com.lesco.process.process.cm;
import org.compiere.process.*;
import org.compiere.util.*;
import java.sql.*;
import java.util.*;

public class MDI_MRChecks
{
	int m_int_prv_status, m_int_curr_status,m_int_range,m_int_tarif,m_int_custID;
	int m_int_rsetno, m_int_corrMonthUnits, m_int_setno, m_int_DOCID, m_int_previusResetNo,m_int_VOLTSPHASEWIRES;
	double m_dbl_prs_mr,m_dbl_prv_mr;
	double m_dbl_adv_units,m_dbl_MF;
	//for old meter replacement case.
	String m_str_Type="";

	cls_OutCome m_cls_OutCome=new cls_OutCome();
	cls_MeterReplacementData m_obj_MeterReplacementData;
	pbl_cls_CMDocument m_doc_userData = new pbl_cls_CMDocument();
	MDI_TBL_MRCHECKS obj_cls_TBL_MRCHECKS  = new MDI_TBL_MRCHECKS();
	TBL_MD_ERRORS obj_cls_TBL_MD_ERRORS = new TBL_MD_ERRORS();
	TBL_MRCHECKERRORS obj_cls_TBL_MRCHECKERRORS = new TBL_MRCHECKERRORS();

public MDI_MRChecks(int p_int_prv_status, int p_int_curr_status,double p_dbl_prs_mr,double p_dbl_prv_mr,int p_int_range,double p_dbl_adv_units,double p_dbl_MF, int p_int_tarif, int p_int_custID,String p_str_Type,int p_int_corrMonthUnits,int p_int_setno, int p_int_DOCID)
{
	m_int_setno = p_int_setno;
	m_int_corrMonthUnits=p_int_corrMonthUnits;
	m_str_Type=p_str_Type;
	m_int_prv_status=p_int_prv_status;
	m_int_curr_status=p_int_curr_status;
	m_dbl_prs_mr=p_dbl_prs_mr;
	m_dbl_prv_mr=p_dbl_prv_mr;
	m_int_range=p_int_range;
	m_dbl_adv_units=p_dbl_adv_units;
	m_dbl_MF = p_dbl_MF;
	m_int_tarif=p_int_tarif;
	m_int_custID=p_int_custID;
	m_int_DOCID = p_int_DOCID;

	System.out.println("********** ***************************  ");
	System.out.println("********** m_int_prv_status 	= "+ m_int_prv_status);
	System.out.println("********** m_int_curr_status 	= "+ m_int_curr_status);
	System.out.println("********** m_dbl_prv_mr 		= "+ m_dbl_prv_mr);
	System.out.println("********** m_dbl_prs_mr 		= "+ m_dbl_prs_mr);
	System.out.println("********** m_int_range 			= "+ m_int_range);
	System.out.println("********** m_dbl_adv_units 		= "+ m_dbl_adv_units);
	System.out.println("********** m_dbl_MF 			= "+ m_dbl_MF);
	System.out.println("********** m_int_tarif 			= "+ m_int_tarif);
	System.out.println("********** m_int_setno 			= "+ m_int_setno);
	System.out.println("********** m_int_corrMonthUnits = "+ m_int_corrMonthUnits);
	System.out.println("********** m_str_Type 			= "+ m_str_Type);
}
public MDI_MRChecks(int p_int_prv_status, int p_int_curr_status,double p_dbl_prs_mr,double p_dbl_prv_mr,int p_int_range,double p_dbl_adv_units,double p_dbl_MF, int p_int_tarif, String p_str_Type, int p_int_custID,int p_int_rsetno,int p_int_corrMonthUnits, int p_int_setno, int p_int_DOCID)
{
	m_int_setno = p_int_setno;
	m_int_corrMonthUnits=p_int_corrMonthUnits;
	m_int_rsetno = p_int_rsetno;
	m_str_Type=p_str_Type;
	m_int_prv_status=p_int_prv_status;
	m_int_curr_status=p_int_curr_status;
	m_dbl_prs_mr=p_dbl_prs_mr;
	m_dbl_prv_mr=p_dbl_prv_mr;
	m_int_range=p_int_range;
	m_dbl_adv_units=p_dbl_adv_units;
	m_dbl_MF = p_dbl_MF;
	m_int_tarif=p_int_tarif;
	m_int_custID=p_int_custID;
	m_int_DOCID = p_int_DOCID;

	System.out.println("********** ***************************  ");
	System.out.println("********** ***************************  ");
	System.out.println("********** m_int_prv_status 	= "+ m_int_prv_status);
	System.out.println("********** m_int_curr_status 	= "+ m_int_curr_status);
	System.out.println("********** m_dbl_prv_mr 		= "+ m_dbl_prv_mr);
	System.out.println("********** m_dbl_prs_mr 		= "+ m_dbl_prs_mr);
	System.out.println("********** m_int_range 			= "+ m_int_range);
	System.out.println("********** m_dbl_adv_units 		= "+ m_dbl_adv_units);
	System.out.println("********** m_dbl_MF 			= "+ m_dbl_MF);
	System.out.println("********** m_int_tarif 			= "+ m_int_tarif);
	System.out.println("********** m_int_setno 			= "+ m_int_setno);
	System.out.println("********** m_int_corrMonthUnits = "+ m_int_corrMonthUnits);
	System.out.println("********** m_str_Type 			= "+ m_str_Type);

	pbl_cls_Document userDoc = new pbl_cls_Document ();
	userDoc.prt_vid_setQuery("SELECT CMD_RESETNO FROM TBL_MD_CUSTOMERMETERDETAILS WHERE CMD_CUST_ID_REF = "+ m_int_custID +" AND CMD_SETNO = "+ m_int_setno +" AND CMD_METERCATEGORY = "+ 3 +" AND CMD_METERSTATUS IN (0,4,5,6,8)");
	try
	{
		m_int_previusResetNo = Integer.parseInt(userDoc.pbl_bln_executeQuery(1));
	}
	catch(Exception e)
	{
		e.printStackTrace();
		System.out.println("**** Error in getting PRV Reset No.");
	}
}

// ***********//

public MDI_MRChecks(double p_dbl_prs_mr,int p_int_prv_status, int p_int_curr_status,double p_dbl_prv_mr,int p_int_range,double p_dbl_adv_units,double p_dbl_MF, int p_int_tarif, int p_int_custID,String p_str_Type,int p_int_corrMonthUnits,int p_int_setno, int p_int_DOCID,int p_int_VOLTSPHASEWIRES)
{
	m_int_setno = p_int_setno;
	m_int_corrMonthUnits=p_int_corrMonthUnits;
	m_str_Type=p_str_Type;
	m_int_prv_status=p_int_prv_status;
	m_int_curr_status=p_int_curr_status;
	m_dbl_prs_mr=p_dbl_prs_mr;
	m_dbl_prv_mr=p_dbl_prv_mr;
	m_int_range=p_int_range;
	m_dbl_adv_units=p_dbl_adv_units;
	m_dbl_MF = p_dbl_MF;
	m_int_tarif=p_int_tarif;
	m_int_custID=p_int_custID;
	m_int_DOCID = p_int_DOCID;
	m_int_VOLTSPHASEWIRES = p_int_VOLTSPHASEWIRES;
	System.out.println("********** ***************************  ");
	System.out.println("********** m_int_prv_status 	= "+ m_int_prv_status);
	System.out.println("********** m_int_curr_status 	= "+ m_int_curr_status);
	System.out.println("********** m_dbl_prv_mr 		= "+ m_dbl_prv_mr);
	System.out.println("********** m_dbl_prs_mr 		= "+ m_dbl_prs_mr);
	System.out.println("********** m_int_range 			= "+ m_int_range);
	System.out.println("********** m_dbl_adv_units 		= "+ m_dbl_adv_units);
	System.out.println("********** m_dbl_MF 			= "+ m_dbl_MF);
	System.out.println("********** m_int_tarif 			= "+ m_int_tarif);
	System.out.println("********** m_int_setno 			= "+ m_int_setno);
	System.out.println("********** m_int_corrMonthUnits = "+ m_int_corrMonthUnits);
	System.out.println("********** m_str_Type 			= "+ m_str_Type);
}
public MDI_MRChecks(int p_int_prv_status, int p_int_curr_status,double p_dbl_prs_mr,double p_dbl_prv_mr,int p_int_range,double p_dbl_adv_units,double p_dbl_MF, int p_int_tarif, int p_int_custID,String p_str_Type,int p_int_rsetno,int p_int_corrMonthUnits, int p_int_setno, int p_int_DOCID,int p_int_VOLTSPHASEWIRES)
{
	m_int_setno = p_int_setno;
	m_int_corrMonthUnits=p_int_corrMonthUnits;
	m_int_rsetno = p_int_rsetno;
	m_str_Type=p_str_Type;
	m_int_prv_status=p_int_prv_status;
	m_int_curr_status=p_int_curr_status;
	m_dbl_prs_mr=p_dbl_prs_mr;
	m_dbl_prv_mr=p_dbl_prv_mr;
	m_int_range=p_int_range;
	m_dbl_adv_units=p_dbl_adv_units;
	m_dbl_MF = p_dbl_MF;
	m_int_tarif=p_int_tarif;
	m_int_custID=p_int_custID;
	m_int_DOCID = p_int_DOCID;
	m_int_VOLTSPHASEWIRES = p_int_VOLTSPHASEWIRES;
	System.out.println("********** ***************************  ");
	System.out.println("********** ***************************  ");
	System.out.println("********** m_int_prv_status 	= "+ m_int_prv_status);
	System.out.println("********** m_int_curr_status 	= "+ m_int_curr_status);
	System.out.println("********** m_dbl_prv_mr 		= "+ m_dbl_prv_mr);
	System.out.println("********** m_dbl_prs_mr 		= "+ m_dbl_prs_mr);
	System.out.println("********** m_int_range 			= "+ m_int_range);
	System.out.println("********** m_dbl_adv_units 		= "+ m_dbl_adv_units);
	System.out.println("********** m_dbl_MF 			= "+ m_dbl_MF);
	System.out.println("********** m_int_tarif 			= "+ m_int_tarif);
	System.out.println("********** m_int_setno 			= "+ m_int_setno);
	System.out.println("********** m_int_corrMonthUnits = "+ m_int_corrMonthUnits);
	System.out.println("********** m_str_Type 			= "+ m_str_Type);


	pbl_cls_Document userDoc = new pbl_cls_Document ();
	userDoc.prt_vid_setQuery("SELECT CMD_RESETNO FROM TBL_MD_CUSTOMERMETERDETAILS WHERE CMD_CUST_ID_REF = "+ m_int_custID +" AND CMD_SETNO = "+ m_int_setno +" AND CMD_METERCATEGORY = "+ 3 +" AND CMD_METERSTATUS IN (0,4,5,6,8)");
	try
	{
		m_int_previusResetNo = Integer.parseInt(userDoc.pbl_bln_executeQuery(1));
	}
	catch(Exception e)
	{
		e.printStackTrace();
		System.out.println("**** Error in getting PRV Reset No.");
	}
}

private int prv_int_maxOfRange()
{
	int int_range = m_int_range;
	if ((m_str_Type.trim().equalsIgnoreCase("1") || m_str_Type.trim().equalsIgnoreCase("2")))
	{
		int_range = int_range - 2;
	}
	else
	{
		int_range = int_range - 3;
	}
	
	int int_max=1;
	for (int i=0; i<int_range; i++)
		int_max *= 10;
	return 	int_max;

}//end of prv_int_maxOfRange()



public cls_OutCome pbl_cls_OC_performMRChecks()
{

	if ( !(m_str_Type.trim().equalsIgnoreCase("1") || m_str_Type.trim().equalsIgnoreCase("2")))
	{
		m_int_prv_status = m_int_prv_status == 7 ? 6 : m_int_prv_status;
	}

	if ( !(m_str_Type.trim().equalsIgnoreCase("1") || m_str_Type.trim().equalsIgnoreCase("2")))
	{
		if (m_dbl_prs_mr == -1.0 && m_dbl_adv_units == -1.0 && m_int_curr_status == 0 && m_int_rsetno == -1)
		{
			m_cls_OutCome.pbl_vid_setUnitsToBeBilled(0);
			m_cls_OutCome.pbl_vid_setError(3549);
			return m_cls_OutCome;
		}
	}
	else
	{
		if (m_dbl_prs_mr == -1.0 && m_dbl_adv_units == -1.0 && m_int_curr_status == 0)
		{
			m_cls_OutCome.pbl_vid_setUnitsToBeBilled(0);
			m_cls_OutCome.pbl_vid_setError(3549);
			return m_cls_OutCome;
		}
	}

	int m_int_prviousU2BB = 0;
	if (m_int_curr_status==6)
	{


		m_obj_MeterReplacementData= new cls_MeterReplacementData(m_int_custID,m_int_setno,Integer.parseInt(m_str_Type),m_int_DOCID);

		if (!m_obj_MeterReplacementData.pbl_bln_isMCODataExist())
		{
			m_cls_OutCome.pbl_vid_setError(3048);
			return m_cls_OutCome;

		}
		m_dbl_prv_mr = m_obj_MeterReplacementData.pbl_flt_getInitialMR();
		m_dbl_MF = m_obj_MeterReplacementData.pbl_flt_getInitialfMF();
		m_int_previusResetNo = m_obj_MeterReplacementData.pbl_int_getResetNo();
		m_int_prviousU2BB    = m_obj_MeterReplacementData.pbl_int_getU2BB();


	}
	else
	{
		m_obj_MeterReplacementData= new cls_MeterReplacementData(m_int_custID,m_int_setno,Integer.parseInt(m_str_Type),m_int_DOCID);
		if (m_obj_MeterReplacementData.pbl_bln_isMCOExist())
		{
			m_cls_OutCome.pbl_vid_setError(3047);
			return m_cls_OutCome;

		}
	}

	    System.out.println("================================================== m_int_custID = "+m_int_custID);
		System.out.println("================================================== m_dbl_prv_mr = "+m_dbl_prv_mr);
		System.out.println("================================================== m_dbl_prs_mr = "+m_dbl_prs_mr);
		System.out.println("================================================== m_dbl_adv_units(Before) = "+m_dbl_adv_units);
		System.out.println("================================================== m_int_prviousU2BB = "+m_int_prviousU2BB);
		System.out.println("================================================== m_dbl_MF = "+m_dbl_MF);
		System.out.println("================================================== m_str_Type = "+m_str_Type);
		System.out.println("================================================== m_int_VOLTSPHASEWIRES = "+m_int_VOLTSPHASEWIRES);

	System.out.println(m_int_prv_status+",\t"+ m_int_curr_status+",\t"+ prv_int_isPrsReadingGiven()+",\t"+ prv_int_isAdvUnitsGiven()+",\t"+ prv_int_isPrsReadingGreaterThanPrv());
	String str_cal_error=obj_cls_TBL_MRCHECKS.getCal_Error(m_int_prv_status, m_int_curr_status, prv_int_isPrsReadingGiven(), prv_int_isAdvUnitsGiven(), prv_int_isPrsReadingGreaterThanPrv());

	System.out.println("Perform Cal/Error = "+str_cal_error);

	if (str_cal_error.equalsIgnoreCase("E13"))
		str_cal_error="E1";
	else if (str_cal_error.equalsIgnoreCase("E123"))
		str_cal_error="E12";

	if (str_cal_error.equalsIgnoreCase("NA"))
	{
		m_cls_OutCome.pbl_vid_setError(3507);
		return m_cls_OutCome;

	}

		double flt_result = m_dbl_prs_mr - m_dbl_prv_mr;

		if ( (m_int_VOLTSPHASEWIRES == 0 ||m_int_VOLTSPHASEWIRES == 1 ||m_int_VOLTSPHASEWIRES == 2 ||m_int_VOLTSPHASEWIRES == 3 || m_int_VOLTSPHASEWIRES == 4) && m_str_Type.equals("3") )
		{
			flt_result = prv_dbl_Round2DP(flt_result);
			m_dbl_adv_units = prv_dbl_Round2DP(m_dbl_adv_units);
		}
		if ( (m_int_VOLTSPHASEWIRES == 5 || m_int_VOLTSPHASEWIRES == 6) && m_str_Type.equals("3") )
		{
			flt_result = prv_dbl_Round3DP(flt_result);
			m_dbl_adv_units = prv_dbl_Round3DP(m_dbl_adv_units);
		}
		if ( (m_int_VOLTSPHASEWIRES == 5 || m_int_VOLTSPHASEWIRES == 6) && ( m_str_Type.equals("2") || m_str_Type.equals("1") ) )
		{
			flt_result = prv_dbl_Round2DP(flt_result);
			m_dbl_adv_units = prv_dbl_Round2DP(m_dbl_adv_units);
		}

	System.out.println("================================================== m_dbl_adv_units(After) = "+m_dbl_adv_units);

	if ( !(m_str_Type.trim().equalsIgnoreCase("1") || m_str_Type.trim().equalsIgnoreCase("2")))
	{

		//get through query previous reset no of customer of particular setno and category for mdi meters..
		System.out.println("********** m_int_prv_status 	= "+ m_int_prv_status);
		System.out.println("********** m_int_curr_status 	= "+ m_int_curr_status);

		System.out.println("********** m_dbl_prv_mr 		= "+ m_dbl_prv_mr);
		System.out.println("********** m_dbl_prs_mr 		= "+ m_dbl_prs_mr);
		System.out.println("********** m_int_range 			= "+ m_int_range);
		System.out.println("********** m_dbl_adv_units 		= "+ m_dbl_adv_units);
		System.out.println("********** m_int_VOLTSPHASEWIRES= "+ m_int_VOLTSPHASEWIRES);
		System.out.println("********** m_dbl_MF 			= "+ m_dbl_MF);
		System.out.println("********** m_int_tarif 			= "+ m_int_tarif);
		System.out.println("********** m_int_setno 			= "+ m_int_setno);
		System.out.println("********** m_int_corrMonthUnits = "+ m_int_corrMonthUnits);
		System.out.println("********** m_str_Type 			= "+ m_str_Type);

		if (m_dbl_prs_mr == -1 && m_dbl_adv_units == -1 && m_int_rsetno == -1)
		{
			m_cls_OutCome.pbl_vid_setError(3549);
			return m_cls_OutCome;
		}

		if (m_dbl_prs_mr == -1)
		{
			m_cls_OutCome.pbl_vid_setError(3547);
			return m_cls_OutCome;
		}
		if (m_dbl_adv_units == -1)
		{
			m_cls_OutCome.pbl_vid_setError(3548);
			return m_cls_OutCome;
		}

		if (m_int_rsetno == -1)
		{
			m_cls_OutCome.pbl_vid_setError(3543);
			return m_cls_OutCome;
		}

		//m_cls_OutCome.pbl_vid_setUnitsToBeBilled( (m_int_curr_status==6 ? (int)m_dbl_adv_units : (int)Math.ceil(m_dbl_adv_units *m_dbl_MF)));

		m_cls_OutCome.pbl_vid_setUnitsToBeBilled( Math.max(m_int_prviousU2BB, (int)Math.round(m_dbl_adv_units *m_dbl_MF)));
		if (m_dbl_prv_mr > m_dbl_prs_mr)
		{
			m_cls_OutCome.pbl_vid_setError(3553);

		}



		System.out.println("=*=*=*=*=*=*=*=*=*=*=*=*=*=*=*=*=*=*=*=*=*=*=*=*= [ flt_result ] ="+flt_result+"*****"+m_str_Type+"********"+m_int_VOLTSPHASEWIRES);
		System.out.println("=*=*=*=*=*=*=*=*=*=*=*=*=*=*=*=*=*=*=*=*=*=*=*=*= [ m_dbl_adv_units ] =" + m_dbl_adv_units+"*****"+m_str_Type+"********"+m_int_VOLTSPHASEWIRES );

		if ( flt_result != m_dbl_adv_units)
		{
			System.out.println("=*=*=*=*=*=*=*=*=*=*=*=*=*=*=*=*=*=*=*=*=*=*=*=*= [ flt_result ] ="+flt_result+"*****"+m_str_Type+"********"+m_int_VOLTSPHASEWIRES);
			System.out.println("=*=*=*=*=*=*=*=*=*=*=*=*=*=*=*=*=*=*=*=*=*=*=*=*= [ m_dbl_adv_units ] =" + m_dbl_adv_units+"*****"+m_str_Type+"********"+m_int_VOLTSPHASEWIRES );

			m_cls_OutCome.pbl_vid_setError(3552);

		}



		if ((m_int_rsetno - m_int_previusResetNo) != 1)
		{
			m_cls_OutCome.pbl_vid_setError(3554);

		}



		return m_cls_OutCome;
	}



	if (str_cal_error.equalsIgnoreCase("C30") )
	{


		//C0
//		if(prv_int_isPrsReadingGreaterThanZero()==0 || prv_int_isPrsReadingInRange()==0)
		System.out.println("________*********** before prv_int_isPrsReadingInRange()");
		if(prv_int_isPrsReadingInRange()==0)
			return m_cls_OutCome;
		System.out.println("________*********** after prv_int_isPrsReadingInRange()");



		m_cls_OutCome.pbl_vid_setUnitsToBeBilled((int)Math.round((m_dbl_prs_mr-m_dbl_prv_mr)*m_dbl_MF));
		//C1
		System.out.println("________*********** before prv_int_isAdvanceUnitsEqualsCalUnits()");
		if ( m_str_Type.trim().equalsIgnoreCase("1") || m_str_Type.trim().equalsIgnoreCase("2"))
			if(prv_int_isAdvanceUnitsEqualsCalUnits()==0)
			{

				System.out.println("Units/mdi advance not equal to the units/mdi to be billed.");
			}

		System.out.println("________*********** after prv_int_isAdvanceUnitsEqualsCalUnits()");
		prv_vid_waring();
		return m_cls_OutCome;


	}
	else if (str_cal_error.equalsIgnoreCase("C50"))
	{
		//C0
//		if(prv_int_isPrsReadingGreaterThanZero()==0 || prv_int_isPrsReadingInRange()==0)
		if(prv_int_isPrsReadingInRange()==0)

			return m_cls_OutCome;

//		if ( !(m_str_Type.trim().equalsIgnoreCase("1") || m_str_Type.trim().equalsIgnoreCase("2")))
//		{
//			m_cls_OutCome.pbl_vid_setUnitsToBeBilled((int)Math.ceil(m_dbl_adv_units *m_dbl_MF));
//		}
//		else
		m_cls_OutCome.pbl_vid_setUnitsToBeBilled((int)Math.round((m_dbl_prs_mr-m_dbl_prv_mr)*m_dbl_MF));

		//C2

		//C3
		prv_vid_AdvUnitsShouldBeGiven();
		prv_vid_waring();
		return m_cls_OutCome;

	}
	else if (str_cal_error.equalsIgnoreCase("C31"))
	{
		if ( !(m_str_Type.trim().equalsIgnoreCase("1") || m_str_Type.trim().equalsIgnoreCase("2")))
		{

		}
		//C0
//		if(prv_int_isPrsReadingGreaterThanZero()==0 || prv_int_isPrsReadingInRange()==0)
		if(prv_int_isPrsReadingInRange()==0)

			return m_cls_OutCome;

//		if ( !(m_str_Type.trim().equalsIgnoreCase("1") || m_str_Type.trim().equalsIgnoreCase("2")))
//		{
//			m_cls_OutCome.pbl_vid_setUnitsToBeBilled((int)Math.ceil(m_dbl_adv_units *m_dbl_MF));
//		}
//		else
		m_cls_OutCome.pbl_vid_setUnitsToBeBilled((int)Math.round((prv_int_maxOfRange()  + m_dbl_prs_mr - m_dbl_prv_mr)*m_dbl_MF));

		//C1
		if ( m_str_Type.trim().equalsIgnoreCase("1") || m_str_Type.trim().equalsIgnoreCase("2"))
			if(prv_int_isAdvanceUnitsEqualsCalUnits()==0)
			{
				System.out.println("Units/mdi advance not equal to the units/mdi to be billed.");
			}


		prv_vid_waring();
		return m_cls_OutCome;


	}
	else if (str_cal_error.equalsIgnoreCase("C33"))
	{

		//C0
//		if(prv_int_isPrsReadingGreaterThanZero()==0 || prv_int_isPrsReadingInRange()==0)
		if(prv_int_isPrsReadingInRange()==0)

			return m_cls_OutCome;

//		if ( !(m_str_Type.trim().equalsIgnoreCase("1") || m_str_Type.trim().equalsIgnoreCase("2")))
//		{
//			m_cls_OutCome.pbl_vid_setUnitsToBeBilled((int)Math.ceil(m_dbl_adv_units *m_dbl_MF));
//		}
//		else
		 m_cls_OutCome.pbl_vid_setUnitsToBeBilled((int)Math.round(m_int_prviousU2BB) + (int)Math.round((m_dbl_prs_mr-m_dbl_prv_mr)*m_dbl_MF ));

		//C1
		if ( m_str_Type.trim().equalsIgnoreCase("1") || m_str_Type.trim().equalsIgnoreCase("2"))
			if(prv_int_isAdvanceUnitsEqualsCalUnits()==0)
			{
				System.out.println("Units/mdi advance not equal to the units/mdi to be billed.");
			}

		prv_vid_waring();
		return m_cls_OutCome;


	}
	else if (str_cal_error.equalsIgnoreCase("C53"))
	{

		//C0
//		if(prv_int_isPrsReadingGreaterThanZero()==0 || prv_int_isPrsReadingInRange()==0)
		if(prv_int_isPrsReadingInRange()==0)

			return m_cls_OutCome;

//		if ( !(m_str_Type.trim().equalsIgnoreCase("1") || m_str_Type.trim().equalsIgnoreCase("2")))
//		{
//			m_cls_OutCome.pbl_vid_setUnitsToBeBilled((int)Math.ceil(m_dbl_adv_units *m_dbl_MF));
//		}
		else
		m_cls_OutCome.pbl_vid_setUnitsToBeBilled((int)Math.round(m_int_prviousU2BB) + (int)Math.round((m_dbl_prs_mr-m_dbl_prv_mr)*m_dbl_MF));

		//C2


		prv_vid_AdvUnitsShouldBeGiven();
		prv_vid_waring();
		return m_cls_OutCome;

	}




/*	else if (str_cal_error.equalsIgnoreCase("C39"))
	{

		int int_avgUnits = 0 ;
		String str_query;


		str_query = " select round(avg(umrmd_unitstobebilled)) "+
					" from TBL_MRDETAIL inner join TBL_DOC_INDEX "+
					" on umrd_doc_id_ref = doc_id "+
					" inner join TBL_MD_BILLINGCYCLES "+
					" on doc_billcyc_id_ref = billcyc_id "+
					" inner join TBL_MRMETERDETAIL "+
					" on umrmd_umrd_id_ref = umrd_id "+
					" where  doc_doct_id_ref in (5,6,112) and  doc_currentversion = umrd_version and  umrd_cust_id_ref = "+m_int_custID+" "+
					" and umrmd_setno = "+m_int_setno +" "+
					" and UMRMD_METERCATEGORY = "+m_str_Type +" AND umrmd_unitstobebilled > 0 AND NVL(UMRMD_CONSUMPTIONCODE,0) NOT IN (6) "+
					" and to_char (billcyc_month,'yyyymmdd') > to_char((select min (ADD_MONTHS (billcyc_month,-12)) as correspondingmonth from TBL_MD_BILLINGCYCLES inner join TBL_DOC_INDEX on billcyc_id = doc_billcyc_id_ref where billcyc_iscurrent in (1,2) and doc_id = "+ m_int_DOCID +" ),'yyyymmdd') "+
					" and to_char (billcyc_month,'yyyymmdd') < to_char ((select min(billcyc_month) as CurrentMonth from TBL_MD_BILLINGCYCLES inner join TBL_DOC_INDEX on billcyc_id = doc_billcyc_id_ref where billcyc_iscurrent in (1,2) and doc_id = "+ m_int_DOCID +" ) ,'yyyymmdd') ";

		m_doc_userData.prt_vid_setQuery(str_query);

		try
		{
			 str_query = m_doc_userData.pbl_bln_executeQuery(1);
			 if ( ! (str_query == null || str_query.equalsIgnoreCase("")))
			 	int_avgUnits = Integer.parseInt(str_query);
		}
		catch(Exception e)
		{

		}


		System.out.println("************************************************************* ");
		System.out.println("int_avgUnits = "+ int_avgUnits);
		System.out.println("************************************************************* ");
		System.out.println("int_correspondingMonthUnits = "+ m_int_corrMonthUnits);
		if (m_int_corrMonthUnits == 0 && int_avgUnits == 0)
			m_cls_OutCome.pbl_vid_setUnitsToBeBilled(0);
		else if (m_int_corrMonthUnits >= int_avgUnits )
			m_cls_OutCome.pbl_vid_setUnitsToBeBilled(m_int_corrMonthUnits);
		else if (m_int_corrMonthUnits < int_avgUnits )
			m_cls_OutCome.pbl_vid_setUnitsToBeBilled(int_avgUnits);


			//C2

		prv_vid_waring();
		return m_cls_OutCome;
	}
*/

	else if (str_cal_error.equalsIgnoreCase("C39"))
		{
			double dbl_avgUnits = 0 ;
			String str_query;
			str_query = " select trunc(avg(umrmd_unitstobebilled)) "+ //* (case when (sum(case when NVL(UMRMD_CONSUMPTIONCODE,0) = 1 then NVL(UMRMD_CONSUMPTIONCODE,0) else 0 END)) = 11 then -1 else 1 end)) counter  "+
						" from TBL_MRDETAIL inner join TBL_DOC_INDEX "+
						" on umrd_doc_id_ref = doc_id "+
						" inner join TBL_MD_BILLINGCYCLES "+
						" on doc_billcyc_id_ref = billcyc_id "+
						" inner join TBL_MRMETERDETAIL "+
						" on umrmd_umrd_id_ref = umrd_id "+
						" where doc_doct_id_ref in (4,105) and doc_currentversion = umrd_version and  umrd_cust_id_ref = "+m_int_custID+" "+
						" and umrmd_setno = "+m_int_setno +" "+
						" and UMRMD_METERCATEGORY = "+m_str_Type +" AND umrmd_unitstobebilled > 0 AND NVL(UMRMD_CONSUMPTIONCODE,0) NOT IN (4,6) "+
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
						" and UMRMD_METERCATEGORY = "+m_str_Type +" AND umrmd_unitstobebilled > 0 AND NVL(UMRMD_CONSUMPTIONCODE,0) = 6 "+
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
				int_errorcode += obj_cls_TBL_MRCHECKERRORS.getCol1(prv_int_isPrsReadingGiven());
			}
			else if (str_cal_error.charAt(i)=='2')

			{
				int_errorcode += obj_cls_TBL_MRCHECKERRORS.getCol2(prv_int_isAdvUnitsGiven());
			}


			else if (str_cal_error.charAt(i)=='3')
			{
				int_errorcode += obj_cls_TBL_MRCHECKERRORS.getCol3(prv_int_isPrsReadingGreaterThanPrv());
			}
		}//end of for loop
		System.out.println("Error code *************"+int_errorcode+"***********");
		if(int_errorcode > 0 )
		{
/*			if ( !(m_str_Type.trim().equalsIgnoreCase("1") || m_str_Type.trim().equalsIgnoreCase("2")))
			{
				if (int_errorcode==1)
					m_cls_OutCome.pbl_vid_setError(3547);
				else if (int_errorcode==2)
					m_cls_OutCome.pbl_vid_setError(3548);
				else if (int_errorcode==12)
					m_cls_OutCome.pbl_vid_setError(3548);
				return m_cls_OutCome;

			}
*/
			m_cls_OutCome.pbl_vid_setError(3500 + int_errorcode);
			return m_cls_OutCome;
		}
	}


	// Updated 15-03-2009

		if (m_dbl_prs_mr >= 0 && m_dbl_prv_mr >= 0 && m_int_prv_status == 0 && m_int_curr_status == 0   )
	    {
	    	m_cls_OutCome.pbl_vid_setUnitsToBeBilled( (int)Math.round((m_dbl_prs_mr-m_dbl_prv_mr)*m_dbl_MF));
	    }

	// End 15-03-2009 Updated

return m_cls_OutCome;

}//end of prv_vid_performMRChecks

private int prv_int_isPrsReadingGiven()
{

	if (m_dbl_prs_mr != -1.0)
		return 1;
	else
	{
		return 0;
	}
}//end of prv_int_isPrsReadingGiven()

private void showReadingNotGiven()
{
	if ( !(m_str_Type.trim().equalsIgnoreCase("1") || m_str_Type.trim().equalsIgnoreCase("2")))
	{
		m_cls_OutCome.pbl_vid_setError(3547);
		return;
	}
		m_cls_OutCome.pbl_vid_setError(3501);

}
private int prv_int_isPrsReadingGreaterThanZero()
{

	if (m_dbl_prs_mr > -1)
	{

		return 1;
	}
	else
	{

		m_cls_OutCome.pbl_vid_setError(3508);
		return 0;
	}
}//end of prv_int_isPrsReadingGiven()

private int prv_int_isAdvUnitsGiven()
{
	if ( !(m_str_Type.trim().equalsIgnoreCase("1") || m_str_Type.trim().equalsIgnoreCase("2")))
	{

	}
	if (m_dbl_adv_units != -1.0)
		return 1;
	else
		return 0;
}//end of prv_int_isAdvUnitsGiven()

private void prv_vid_AdvUnitsShouldBeGiven()
{
	if ( !(m_str_Type.trim().equalsIgnoreCase("1") || m_str_Type.trim().equalsIgnoreCase("2")))
	{
		return;
	}
	if ( !(m_str_Type.trim().equalsIgnoreCase("1") || m_str_Type.trim().equalsIgnoreCase("2")))
	{
		m_cls_OutCome.pbl_vid_setError(3548);
		return;
	}

	m_cls_OutCome.pbl_vid_setError(3504);

}//end of prv_int_isAdvUnitsGiven()
private int prv_int_isPrsReadingGreaterThanPrv()
{
	if ( !(m_str_Type.trim().equalsIgnoreCase("1") || m_str_Type.trim().equalsIgnoreCase("2")))
	{
		//return 1;
	}
	if (m_dbl_prs_mr >= m_dbl_prv_mr)
		return 1;
	else
		return 0;
}//end of prv_int_isAdvUnitsGiven()

private int prv_int_isPrsReadingInRange()
{

	if ( !(m_str_Type.trim().equalsIgnoreCase("1") || m_str_Type.trim().equalsIgnoreCase("2")))
	{
		return 1;
	}
	int int_upperbound = 1;
	for (int i=0; i</*m_int_range*/ 10; i++)
		int_upperbound *= 10;

	if (m_dbl_prs_mr>= -1 && m_dbl_prs_mr<int_upperbound)
		return 1;
	else
	{
		m_cls_OutCome.pbl_vid_setError(3509);
		return 0;
	}
}//end of prv_int_isPrsReadingInRange()
private int prv_int_isAdvanceUnitsEqualsCalUnits()
{
	if ( !(m_str_Type.trim().equalsIgnoreCase("1") || m_str_Type.trim().equalsIgnoreCase("2")))
	{
		//check previous cum mdi - present cum mdi * MF should be equal to current mdi charged if not equal show exception .
		return 1;
	}
	System.out.println("**************  m_dbl_adv_units ********* = "+ m_dbl_adv_units);
	System.out.println("************** m_cls_OutCome.pbl_int_getUnitsToBeBilled() ********* = "+ m_cls_OutCome.pbl_int_getUnitsToBeBilled());

	if (m_dbl_adv_units == m_cls_OutCome.pbl_int_getUnitsToBeBilled())
		return 1;
	else
	{
		m_cls_OutCome.pbl_vid_setError(3510);

		return 0;
	}
}//end of prv_int_isAdvanceUnitsEqualsCalUnits()

private void prv_vid_waring()
{
	if ( !(m_str_Type.trim().equalsIgnoreCase("1") || m_str_Type.trim().equalsIgnoreCase("2")))
	{


	}
	if (m_dbl_prs_mr == m_dbl_prv_mr)
	{
		m_cls_OutCome.pbl_vid_setError(3541);
	}
	if (m_dbl_adv_units<0 && m_dbl_adv_units != -1.0 )
	{
		m_cls_OutCome.pbl_vid_setError(3540);
	}


}

private double prv_dbl_Round2DP(double p_dbl_Value)
{
		long lng_Value = Math.round(100 * p_dbl_Value);
		double dbl_Value = (double) ((double)lng_Value / (double)100);
		return dbl_Value;


}
private double prv_dbl_Round3DP(double p_dbl_Value)
{
		long lng_Value = Math.round(1000 * p_dbl_Value);
		double dbl_Value = (double) ((double)lng_Value / (double)1000);
		return dbl_Value;


}
private double prv_dbl_Round4DP(double p_dbl_Value)
{
		long lng_Value = Math.round(10000 * p_dbl_Value);
		double dbl_Value = (double) ((double)lng_Value / (double)10000);
		return dbl_Value;

}



}//end of class MDI_MRChecks

