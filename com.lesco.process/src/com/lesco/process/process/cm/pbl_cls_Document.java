// Version 1.2

package com.lesco.process.process.cm;

import org.compiere.util.*;
import java.util.*;
import java.sql.*;

public class pbl_cls_Document
{
	Hashtable m_hst_rs = new Hashtable();
	Hashtable m_hst_st = new Hashtable();
	Hashtable m_hst_rsmd = new Hashtable();
	String m_str_qry=null;
	Connection m_con_Connection = null;
	Statement m_stm_Statement = null;
	
	CallableStatement m_cstm_Statement = null;

	/**
	 * iDempiere: the connections opened by the StartTransaction methods of this thread. Compiere closed them only in Commit / Rollback; a
	 * method that returned early left the connection (with its uncommitted work) open until the JVM dropped it. {@link #pbl_stc_vid_closeOpen()}
	 * is called after each button run: it rolls back and closes what is still open, i.e. exactly what Compiere never committed.
	 */
	private static final ThreadLocal<java.util.List<Connection>> OPEN = ThreadLocal.withInitial(java.util.ArrayList::new);

	static Connection track(Connection c)
	{
		if (c != null && !OPEN.get().contains(c))
			OPEN.get().add(c);
		return c;
	}

	/** iDempiere: roll back + close the transaction connections this thread left open (see OPEN) */
	public static void pbl_stc_vid_closeOpen()
	{
		for (pbl_cls_Document d : DOCS.get())
		{
			for (Object name : new java.util.ArrayList<Object>(d.m_hst_st.keySet()))
				d.pbl_vid_removeTable(name.toString());
		}
		DOCS.remove();
		for (Connection c : OPEN.get())
		{
			try
			{
				if (c.isClosed())
					continue;
				if (!c.getAutoCommit())
				{
					System.out.println("pbl_cls_Document: uncommitted transaction left open - rolled back");
					c.rollback();
				}
				c.close();
			}
			catch (Exception e)
			{
				e.printStackTrace();
			}
		}
		OPEN.remove();
	}

	public pbl_cls_Document()
	{
		prv_vid_initializeTableNames();
	}
	
	public static pbl_cls_Document prepareDoc(String tables[],int Doc_ID)
	{
		pbl_cls_Document d=new pbl_cls_Document(tables);
		return d;
	}
	public boolean pbl_bln_StartTransaction_CS(String p_str_functionCalling)//CS --> callableStatement
	{
		try{				
			
			if(m_con_Connection == null)
				m_con_Connection = track(DB.createConnection(true, Connection.TRANSACTION_READ_COMMITTED));
			if (null != m_con_Connection)
			{
				
				m_cstm_Statement = m_con_Connection.prepareCall(p_str_functionCalling);
				
				m_cstm_Statement.registerOutParameter(1, Types.INTEGER);
				
				int int_result = m_cstm_Statement.executeUpdate();
				
				int int_functionReturn = 0;
				try
				{
				
					int_functionReturn = Integer.parseInt(m_cstm_Statement.getString(1));
				
				}catch(Exception ex)
				{
				
					int_functionReturn = 0;
				}
				System.out.println("*********** prepareCall "+ int_functionReturn +" Result = " + int_result); 
				System.out.println("Transaction Started For Callable Statement................");
				if(int_functionReturn == 1)
					return true;
				else
					return false;
			}else
			{
				System.out.println("Transaction NOT Started For Callable Statement...........");
				return false;
			}
		}catch(Exception p_obj_exp){
			System.out.println("Exception  @ StartTransaction For Callable Statement()");
			p_obj_exp.printStackTrace();
			return false;
		}
	}
	public String pbl_str_StartTransaction_Fnc_ReturnString(String p_str_functionCalling)//CS --> callableStatement
	{
		try{				
			
			if(m_con_Connection == null){
				m_con_Connection = track(DB.createConnection(true, Connection.TRANSACTION_READ_COMMITTED));
//				m_con_Connection = track(DB.createConnection(false, Connection.TRANSACTION_READ_COMMITTED));
//				m_con_Connection.setAutoCommit(false);
			}
											
			if (null != m_con_Connection)
			{
				System.out.println("query = "+p_str_functionCalling);
				m_cstm_Statement = m_con_Connection.prepareCall(p_str_functionCalling);
				
				m_cstm_Statement.registerOutParameter(1, Types.VARCHAR);
				
				int int_result = m_cstm_Statement.executeUpdate();
				//System.out.println("m_cstm_Statement.executeUpdate()    =====  "+m_cstm_Statement.executeUpdate());
				
				String str_functionReturn = "0";
				try
				{
					str_functionReturn = m_cstm_Statement.getString(1);
				}catch(Exception ex)
				{
					str_functionReturn = "0";
				}
				System.out.println("*********** prepareCall "+ str_functionReturn +" Result = " + int_result); 
				System.out.println("Transaction Started For Callable Statement................");
				return str_functionReturn;
					
			}else
			{
				System.out.println("Transaction NOT Started For Callable Statement...........");
				return "0";
			}
		}catch(Exception p_obj_exp){
			System.out.println("Exception @ StartTransaction For Callable Statement()");
			p_obj_exp.printStackTrace();
			return "0";
		}
	}
	public String pbl_str_StartTransaction_Fnc_ReturnString3(String p_str_functionCalling)//CS --> callableStatement
	{
		try{				
			
			if(m_con_Connection == null){
//				m_con_Connection = track(DB.createConnection(true, Connection.TRANSACTION_READ_COMMITTED));
				m_con_Connection = track(DB.createConnection(false, Connection.TRANSACTION_READ_COMMITTED));
//				m_con_Connection.setAutoCommit(false);
			}
											
			if (null != m_con_Connection)
			{
				System.out.println("query = "+p_str_functionCalling);
				m_cstm_Statement = m_con_Connection.prepareCall(p_str_functionCalling);
				
				m_cstm_Statement.registerOutParameter(1, Types.VARCHAR);
				
				int int_result = m_cstm_Statement.executeUpdate();
				//System.out.println("m_cstm_Statement.executeUpdate()    =====  "+m_cstm_Statement.executeUpdate());
				
				String str_functionReturn = "0";
				try
				{
					str_functionReturn = m_cstm_Statement.getString(1);
				}catch(Exception ex)
				{
					str_functionReturn = "0";
				}
				System.out.println("*********** prepareCall "+ str_functionReturn +" Result = " + int_result); 
				System.out.println("Transaction Started For Callable Statement................");
				return str_functionReturn;
					
			}else
			{
				System.out.println("Transaction NOT Started For Callable Statement...........");
				return "0";
			}
		}catch(Exception p_obj_exp){
			System.out.println("Exception @ StartTransaction For Callable Statement()");
			p_obj_exp.printStackTrace();
			return "0";
		}
	}
	
	
	public String pbl_str_StartTransaction_Fnc_ReturnString_NQ(String p_str_functionCalling)//CS --> callableStatement
	{
		try{				
			
			if(m_con_Connection == null)
				m_con_Connection = track(DB.createConnection(true, Connection.TRANSACTION_READ_COMMITTED));
			if (null != m_con_Connection)
			{
//				System.out.println("query = "+p_str_functionCalling);
				m_cstm_Statement = m_con_Connection.prepareCall(p_str_functionCalling);
				
				m_cstm_Statement.registerOutParameter(1, Types.VARCHAR);
				
				int int_result = m_cstm_Statement.executeUpdate();
				//System.out.println("m_cstm_Statement.executeUpdate()    =====  "+m_cstm_Statement.executeUpdate());
				
				String str_functionReturn = "0";
				try
				{
					str_functionReturn = m_cstm_Statement.getString(1);
				}catch(Exception ex)
				{
					str_functionReturn = "0";
				}
				System.out.println("*********** prepareCall "+ str_functionReturn +" Result = " + int_result); 
				System.out.println("Transaction Started For Callable Statement................");
				return str_functionReturn;
					
			}else
			{
				System.out.println("Transaction NOT Started For Callable Statement...........");
				return "0";
			}
		}catch(Exception p_obj_exp){
			System.out.println("Exception @ StartTransaction For Callable Statement()");
			p_obj_exp.printStackTrace();
			return "0";
		}
	}
	
	public boolean pbl_bln_StartTransaction_CS_TEST()//CS --> callableStatement
	{
		pbl_bln_StartTransaction();
		try{				
			
			if (null != m_con_Connection)
			{
				
				m_cstm_Statement = m_con_Connection.prepareCall("{ ? = call FNC_POST_PRV_BILL(70585057, 7038988, 6057) }");
				m_cstm_Statement.registerOutParameter(1, Types.INTEGER);
				
				int int_result = m_cstm_Statement.executeUpdate();
				int int_functionReturn = 0;
				try
				{
					int_functionReturn = Integer.parseInt(m_cstm_Statement.getString(1));
				}catch(Exception ex)
				{
					int_functionReturn = 0;
				}
				System.out.println("*********** prepareCall "+ int_functionReturn +" Result = " + int_result); 
				System.out.println("Transaction Started For Callable Statement................");
				m_con_Connection.rollback();
				return false;
			}else
			{
				System.out.println("Transaction NOT Started For Callable Statement...........");
				return false;
			}
		}catch(Exception p_obj_exp){
			System.out.println("Exception @ StartTransaction For Callable Statement()");
			p_obj_exp.printStackTrace();
			return false;
		}
	}
	
	public Hashtable pbl_ht_getHashTable(String str_query)
	{
		Hashtable ht_Result = new Hashtable();
     	pbl_cls_Document userDoc = new pbl_cls_Document();
		userDoc.pbl_bln_addNewTable("temp",str_query);
		if(userDoc.pbl_bln_isNextRowAvailable("temp"))
		{
			int int_col_index=1;
			while (!userDoc.pbl_str_getColumnName("temp",int_col_index).equals(""))
			{
				String str_data="";
				str_data = userDoc.pbl_str_getData("temp",userDoc.pbl_str_getColumnName("temp",int_col_index));
				System.out.println("**** Column Name = "+ userDoc.pbl_str_getColumnName("temp",int_col_index));
				System.out.println("**** Column Value = "+ (str_data == null ? "" : str_data));
				if(userDoc.pbl_bln_isColAvailable("temp",userDoc.pbl_str_getColumnName("temp",int_col_index)))
				{
					ht_Result.put(userDoc.pbl_str_getColumnName("temp",int_col_index).toUpperCase(), (str_data == null ? "" : str_data));
					ht_Result.put(userDoc.pbl_str_getColumnName("temp",int_col_index).toLowerCase(), (str_data == null ? "" : str_data));
				}
				++int_col_index ;
			}
			if(ht_Result.size()<1)
				ht_Result = null; 
		}
		else
		{
			pbl_vid_removeTable("temp");
			return null;
		}
		
		return ht_Result;
	}

	public String[] pbl_str_getQueryData(String str_table,String[] str_cols)
	{
		String values[]=new String[str_cols.length];
		for (int i=0;i<str_cols.length;i++)
		{
			values[i]=pbl_str_getData(str_table,str_cols[i]);
			System.out.println("The value obtained here = "+values[i]);
		}
		return values;
	}

	public int pbl_int_getNextDocID()
	{
		int id=1;
		prt_vid_setQuery("SELECT TBL_DOC_INDEX_DOC_ID.nextval FROM DUAL");
		try{
			return id = Integer.parseInt(pbl_bln_executeQuery(1));
		}
		catch(Exception e)
		{
			return 1;
		}
	}

	public pbl_cls_Document(String p_str_arr_names[])
	{
		prv_vid_initializeTableNames();
		if(this.prv_bln_selfPopulate(p_str_arr_names))
			System.out.println("pbl_cls_Document created succesfully");
		else
			System.out.println("\nDocument not created in prepareDoc()_____");
	}

	public void prt_vid_setQuery(String p_str_q)
	{
		m_str_qry=p_str_q;
		System.out.println("*** str_query = "+ m_str_qry);
	}

	public void prt_vid_setQuery_withnoquery(String p_str_q)
	{
		m_str_qry=p_str_q;
//		System.out.println("*** str_query = "+ m_str_qry);
	}

	public boolean pbl_bln_executeQuery()
	{
		Statement stm_s=DB.createStatement();
		try
		{
			System.out.println(m_str_qry);
			stm_s.executeUpdate(m_str_qry);
			stm_s.close();
			return true;
		}catch(Exception p_exp_e)
		{
			System.out.println("Error in pbl_bln_executeQuery()\n");
			p_exp_e.printStackTrace(); 
			try{stm_s.close();}catch(Exception ex){}
			return false;
		}

	}
	
	public boolean pbl_bln_executeQuery_withNoquery()
	{
		Statement stm_s=DB.createStatement();
		try
		{
//			System.out.println(m_str_qry);
			stm_s.executeUpdate(m_str_qry);
			stm_s.close();
			return true;
		}catch(Exception p_exp_e)
		{
			System.out.println("Error in pbl_bln_executeQuery()\n");
			p_exp_e.printStackTrace(); 
			try{stm_s.close();}catch(Exception ex){}
			return false;
		}

	}
	
	
	public String pbl_bln_executeQuery_str(int p_int_conIndex)
	{
		Statement stm_s=DB.createStatement();
		ResultSet rst_rs=null;
		ResultSetMetaData rsmd_rsmd;
		try
		{
			rst_rs=stm_s.executeQuery(m_str_qry);
			if (rst_rs.next())
			{
				rsmd_rsmd=rst_rs.getMetaData();
//				int int_type=rsmd_rsmd.getColumnType(p_int_conIndex);
				String result = "";
					result = rst_rs.getString(p_int_conIndex);
				rst_rs.close();
				stm_s.close();
				return result;
			}
			else 
			{
				rst_rs.close();
				stm_s.close();
				System.out.println("No row selected against query: "+m_str_qry);
				return "";
			}	

		}
		catch(Exception p_exp_e)
		{
			System.out.println("Error in pbl_bln_executeQuery()\n");
			p_exp_e.printStackTrace(); 
			try
			{
				rst_rs.close();
				stm_s.close();
			}
			catch(Exception ex)
			{
			}
			return "";
		}
	}
	
	

	public String pbl_bln_executeQuery(int p_int_conIndex)
	{
		Statement stm_s=DB.createStatement();
		ResultSet rst_rs=null;
		ResultSetMetaData rsmd_rsmd;
		try
		{
			rst_rs=stm_s.executeQuery(m_str_qry);
			if (rst_rs.next())
			{
				rsmd_rsmd=rst_rs.getMetaData();
				int int_type=rsmd_rsmd.getColumnType(p_int_conIndex);
				String result = "";
				if (java.sql.Types.INTEGER == int_type ) result = (new Integer(rst_rs.getInt(p_int_conIndex))).toString();
				else if (java.sql.Types.DATE == int_type || java.sql.Types.TIMESTAMP  == int_type ) result = rst_rs.getDate(p_int_conIndex).toString();
				else if (java.sql.Types.FLOAT == int_type ) result = (new Float(rst_rs.getFloat(p_int_conIndex))).toString();
				else if (java.sql.Types.DOUBLE == int_type ) result = (new Double(rst_rs.getDouble(p_int_conIndex))).toString();
				else if (java.sql.Types.NUMERIC == int_type ) 
				{
					if((double)rst_rs.getDouble(p_int_conIndex) > (int)rst_rs.getInt(p_int_conIndex))
						result = (new Double(rst_rs.getDouble(p_int_conIndex))).toString();
					else
						result = (new Integer(rst_rs.getInt(p_int_conIndex))).toString();
				}
				else result = rst_rs.getString(p_int_conIndex);
				rst_rs.close();
				stm_s.close();
				return result;
			}
			else 
			{
				rst_rs.close();
				stm_s.close();
				System.out.println("No row selected against query: "+m_str_qry);
				return "";
			}	

		}
		catch(Exception p_exp_e)
		{
			System.out.println("Error in pbl_bln_executeQuery()\n");
			p_exp_e.printStackTrace(); 
			try
			{
				rst_rs.close();
				stm_s.close();
			}
			catch(Exception ex)
			{
			}
			return "";
		}
	}

	public boolean pbl_bln_executeQuery(ArrayList p_al_ArrayList)
	{
		try
		{
			System.out.println(m_str_qry);
			PreparedStatement pstm_s=DB.prepareStatement(m_str_qry);
			for (int i=0; i < p_al_ArrayList.size(); i++)
			{
				pstm_s.setString(i+1,p_al_ArrayList.get(i)==null?"":p_al_ArrayList.get(i).toString());
			}
			pstm_s.executeUpdate();
			pstm_s.close();
			return true;
		}catch(Exception p_exp_e)
		{
			System.out.println("Error in pbl_bln_executeQuery()\n");
			p_exp_e.printStackTrace(); 
			return false;
		}
	}

	public int pbl_int_executeQuery(ArrayList p_al_ArrayList)
	{
		
		try
		{
			System.out.println(m_str_qry);
			PreparedStatement pstm_s=DB.prepareStatement(m_str_qry);
			for (int i=0; i < p_al_ArrayList.size(); i++)
			{
				pstm_s.setString(i+1,p_al_ArrayList.get(i).toString());
			}
			
			int rows = pstm_s.executeUpdate();
			pstm_s.close();
			return rows;
		}catch(Exception p_exp_e)
		{
			System.out.println("Error in pbl_bln_executeQuery()\n");
			p_exp_e.printStackTrace(); 
			return 0;
		}
	}

	public String pbl_bln_executeQuery(int p_int_conIndex, ArrayList p_al_ArrayList)
	{
		PreparedStatement pstm_s=DB.prepareStatement(m_str_qry);
		ResultSet rst_rs=null;
		ResultSetMetaData rsmd_rsmd;
		try
		{
			for (int i=0; i < p_al_ArrayList.size(); i++)
			{
				pstm_s.setString(i+1,p_al_ArrayList.get(i).toString());
			}
			rst_rs=pstm_s.executeQuery();
			if (rst_rs.next())
			{
				rsmd_rsmd=rst_rs.getMetaData();
				int int_type=rsmd_rsmd.getColumnType(p_int_conIndex);						
				String result = "";
				if (java.sql.Types.INTEGER == int_type ) result = (new Integer(rst_rs.getInt(p_int_conIndex))).toString();
				else if (java.sql.Types.DATE == int_type || java.sql.Types.TIMESTAMP  == int_type ) result = rst_rs.getDate(p_int_conIndex).toString();
				else if (java.sql.Types.FLOAT == int_type ) result = (new Float(rst_rs.getFloat(p_int_conIndex))).toString();
				else if (java.sql.Types.DOUBLE == int_type ) result = (new Double(rst_rs.getDouble(p_int_conIndex))).toString();
				else if (java.sql.Types.NUMERIC == int_type ) 
				{
					if((double)rst_rs.getDouble(p_int_conIndex) > (int)rst_rs.getInt(p_int_conIndex))
						result = (new Double(rst_rs.getDouble(p_int_conIndex))).toString();
					else
						result = (new Integer(rst_rs.getInt(p_int_conIndex))).toString();
				}
				else result = rst_rs.getString(p_int_conIndex);
				rst_rs.close();
				pstm_s.close();
				return result;
			}
			else 
			{
				System.out.println("No row selected against query: "+m_str_qry);
				rst_rs.close();
				pstm_s.close();
				return "";
			}	

		}
		catch(Exception p_exp_e)
		{
			System.out.println("Error in pbl_bln_executeQuery()\n");
			p_exp_e.printStackTrace(); 
			try
			{
				rst_rs.close();
				pstm_s.close();
			}
			catch(Exception ex)
			{
			}
			return "";
		}
	}

	private void prv_vid_initializeTableNames()
	{
		DOCS.get().add(this); // iDempiere: see pbl_stc_vid_closeOpen
	}

	/** iDempiere: documents of this thread; their result sets still open are closed by pbl_stc_vid_closeOpen (each holds a pooled connection) */
	private static final ThreadLocal<java.util.List<pbl_cls_Document>> DOCS = ThreadLocal.withInitial(java.util.ArrayList::new);

	public int pbl_int_getTotalTables()
	{
			return 1 ;
	}

	public boolean pbl_bln_canIAddMoreTable()
	{
		return true;	
	}

	public boolean pbl_bln_addNewTable(String p_str_table_name, String p_str_q)
	{
		if(!pbl_bln_canIAddMoreTable())
			return false;
		int int_index = m_hst_st.size();
		System.out.println("in pbl_bln_addNewTable() with index____ "+int_index);
		if(!prv_bln_setNewTable(p_str_table_name,p_str_q,int_index))
			return false;
		return true;	
	}

	private boolean prv_bln_setNewTable(String p_str_table_name,String p_str_q,int p_int_index)
	{
		System.out.println("in prv_bln_setNewTable with table name: "+p_str_table_name);
		System.out.println("in prv_bln_setNewTable with query: "+p_str_q);
		try
		{
			if (m_hst_st.get( p_str_table_name.toUpperCase()) != null )
				pbl_vid_removeTable(p_str_table_name);
		 	Statement stm_st = DB.createStatement();
			m_hst_st.put( p_str_table_name.toUpperCase(), stm_st);	
			System.out.println("in prv_bln_setNewTable before st creation");
			ResultSet rst_rs = stm_st.executeQuery(p_str_q);
		 	m_hst_rs.put( p_str_table_name.toUpperCase(), rst_rs);	
		 	m_hst_rsmd.put( p_str_table_name.toUpperCase(), rst_rs.getMetaData());
		 	System.out.println("in prv_bln_setNewTable after rs creation");
		 	if (rst_rs==null)
			{
				m_hst_st.remove(p_str_table_name.toUpperCase());
		 	 	m_hst_rs.remove(p_str_table_name.toUpperCase());
		 	 	m_hst_rsmd.remove(p_str_table_name.toUpperCase());
		 	 	System.out.println("in result set is null");
			}
			else
			{
			 	System.out.println("in result set is not null");	
				ResultSetMetaData rsmd_rsmd = rst_rs.getMetaData();
				m_hst_rsmd.put( p_str_table_name.toUpperCase(), rsmd_rsmd);	
			}
		}catch(Exception p_exp_e)
		{
		 	System.out.println("Error in prv_bln_setNewTable()\n");
			p_exp_e.printStackTrace(); 
			return false;
		}
		return true;
	}
	
	public boolean pbl_bln_addNewTable_withOutQuery(String p_str_table_name, String p_str_q)
	{
		if(!pbl_bln_canIAddMoreTable())
			return false;
		int int_index = m_hst_st.size();
		System.out.println("in pbl_bln_addNewTable() with index____ "+int_index);
		if(!prv_bln_setNewTable_wihtoutquery(p_str_table_name,p_str_q,int_index))
			return false;
		return true;	
	}
	private boolean prv_bln_setNewTable_wihtoutquery(String p_str_table_name,String p_str_q,int p_int_index)
	{
//		System.out.println("in prv_bln_setNewTable with table name: "+p_str_table_name);
//		System.out.println("in prv_bln_setNewTable with query: "+p_str_q);
		try
		{
			if (m_hst_st.get( p_str_table_name.toUpperCase()) != null )
				pbl_vid_removeTable(p_str_table_name);
		 	Statement stm_st = DB.createStatement();
			m_hst_st.put( p_str_table_name.toUpperCase(), stm_st);	
			System.out.println("in prv_bln_setNewTable before st creation");
			ResultSet rst_rs = stm_st.executeQuery(p_str_q);
		 	m_hst_rs.put( p_str_table_name.toUpperCase(), rst_rs);	
		 	m_hst_rsmd.put( p_str_table_name.toUpperCase(), rst_rs.getMetaData());
		 	System.out.println("in prv_bln_setNewTable after rs creation");
		 	if (rst_rs==null)
			{
				m_hst_st.remove(p_str_table_name.toUpperCase());
		 	 	m_hst_rs.remove(p_str_table_name.toUpperCase());
		 	 	m_hst_rsmd.remove(p_str_table_name.toUpperCase());
		 	 	System.out.println("in result set is null");
			}
			else
			{
			 	System.out.println("in result set is not null");	
				ResultSetMetaData rsmd_rsmd = rst_rs.getMetaData();
				m_hst_rsmd.put( p_str_table_name.toUpperCase(), rsmd_rsmd);	
			}
		}catch(Exception p_exp_e)
		{
		 	System.out.println("Error in prv_bln_setNewTable()\n");
			p_exp_e.printStackTrace(); 
			return false;
		}
		return true;
	}

	public boolean pbl_bln_addNewTable(String p_str_table_name, String p_str_q,ArrayList p_al_parameter)
	{
		if(!pbl_bln_canIAddMoreTable())
			return false;
		int int_index = m_hst_st.size();
		System.out.println("in pbl_bln_addNewTable() with index____ "+int_index);
		if(!prv_bln_setNewTable(p_str_table_name,p_str_q,int_index,p_al_parameter))
			return false;
		return true;	
	}

	private boolean prv_bln_setNewTable(String p_str_table_name,String p_str_q,int p_int_index,ArrayList p_al_parameter)
	{
		System.out.println("in prv_bln_setNewTable with table name: "+p_str_table_name);
		System.out.println("in prv_bln_setNewTable with query: "+p_str_q);
		try
		{
			if (m_hst_st.get( p_str_table_name.toUpperCase()) != null )
				pbl_vid_removeTable(p_str_table_name);
		 	//Statement stm_st = DB.createStatement();
			PreparedStatement stm_st=DB.prepareStatement(p_str_q);
			for (int i=0; i < p_al_parameter.size(); i++)
			{
				stm_st.setString(i+1,p_al_parameter.get(i).toString());
			}
			m_hst_st.put( p_str_table_name.toUpperCase(), stm_st);	
			System.out.println("in prv_bln_setNewTable before st creation");
			ResultSet rst_rs = stm_st.executeQuery();
		 	m_hst_rs.put( p_str_table_name.toUpperCase(), rst_rs);	
		 	m_hst_rsmd.put( p_str_table_name.toUpperCase(), rst_rs.getMetaData());
		 	System.out.println("in prv_bln_setNewTable after rs creation");
		 	if (rst_rs==null)
			{
				m_hst_st.remove(p_str_table_name.toUpperCase());
		 	 	m_hst_rs.remove(p_str_table_name.toUpperCase());
		 	 	m_hst_rsmd.remove(p_str_table_name.toUpperCase());
		 	 	System.out.println("in result set is null");
			}
			else
			{
			 	System.out.println("in result set is not null");	
				ResultSetMetaData rsmd_rsmd = rst_rs.getMetaData();
				m_hst_rsmd.put( p_str_table_name.toUpperCase(), rsmd_rsmd);	
			}
		}catch(Exception p_exp_e)
		{
		 	System.out.println("Error in prv_bln_setNewTable()\n");
			p_exp_e.printStackTrace(); 
			return false;
		}
		return true;
	}

	public boolean pbl_bln_isNextRowAvailable(String p_str_table_name)
	{
		int int_index=-1;
 	 	ResultSet rst_rs = (ResultSet)m_hst_rs.get(p_str_table_name.toUpperCase());
		if (rst_rs == null)
			return false;
		try
		{
			if(rst_rs.next())
				return true;
			else
			{	
				pbl_vid_removeTable(p_str_table_name);
				return false;
			}	
		}catch(Exception p_exp_e)
		{
			System.out.println("Error in pbl_bln_isNextRowAvailable()\n");
			p_exp_e.printStackTrace(); 
			return false;
		}
	}
	
	public void pbl_vid_removeTable(String p_str_table_name)
	{
		try
		{
			ResultSet rst_rs = (ResultSet)m_hst_rs.get(p_str_table_name.toUpperCase());
			if ( rst_rs != null )
				rst_rs.close();
		}
		catch(Exception ex)
		{
			System.out.println(" ResultSet already closed ");
		}	
		try
		{
			Statement stm_st = (Statement)m_hst_st.get(p_str_table_name.toUpperCase());
			if ( stm_st != null )
				stm_st.close();
		}
		catch(Exception ex)
		{
			System.out.println(" Statement already closed ");
		}
		m_hst_st.remove(p_str_table_name.toUpperCase());
		m_hst_rs.remove(p_str_table_name.toUpperCase());
		m_hst_rsmd.remove(p_str_table_name.toUpperCase());
	}

	private boolean prv_bln_isColValid(String p_str_table_name, String p_str_col_name)
	{
		try{

		ResultSetMetaData rst_rsmd = (ResultSetMetaData)m_hst_rsmd.get(p_str_table_name.toUpperCase());
		int int_count=rst_rsmd.getColumnCount();
		for (int int_i=1; int_i<=int_count; int_i++)
		{
			if(p_str_col_name.equalsIgnoreCase(rst_rsmd.getColumnName(int_i)))
				return true;
		}
		}catch(Exception p_exp_e){System.out.println("Error in prv_bln_isColValid()\n");p_exp_e.printStackTrace(); return false;}

		return false;

	}

	public boolean pbl_bln_isColAvailable(String p_str_table_name,String p_str_col_name)
	{
		ResultSet rst_rs = (ResultSet)m_hst_rs.get(p_str_table_name.toUpperCase());
		if ( rst_rs == null )
			return false;
			
		if (!prv_bln_isColValid(p_str_table_name, p_str_col_name))
			return false;
		try
		{
			String str_val = pbl_str_getData(p_str_table_name,p_str_col_name);
			if ( str_val == null || str_val == "" )
				return false;
			else
				return true;
		}catch(Exception p_exp_e)
		{
			System.out.println("Error in pbl_bln_isColAvailable()\n");
			p_exp_e.printStackTrace(); 
			return false;
		}
	}
	
	
	public boolean pbl_bln_isColAvailable_str(String p_str_table_name,String p_str_col_name)
	{
		ResultSet rst_rs = (ResultSet)m_hst_rs.get(p_str_table_name.toUpperCase());
		if ( rst_rs == null )
			return false;
			
		if (!prv_bln_isColValid(p_str_table_name, p_str_col_name))
			return false;
		try
		{
			String str_val = pbl_str_getData_str(p_str_table_name,p_str_col_name);
			if ( str_val == null || str_val == "" )
				return false;
			else
				return true;
		}catch(Exception p_exp_e)
		{
			System.out.println("Error in pbl_bln_isColAvailable()\n");
			p_exp_e.printStackTrace(); 
			return false;
		}
	}

	public boolean pbl_bln_isColMandatory(String p_str_table_name,String p_str_col_name)
	{
		ResultSetMetaData rst_rsmd = (ResultSetMetaData)m_hst_rsmd.get(p_str_table_name.toUpperCase());
		if ( rst_rsmd == null )
			return false;
		try{
			int int_count=rst_rsmd.getColumnCount();
			for (int int_i=1; int_i<=int_count; int_i++)
			{
				if(p_str_col_name.equalsIgnoreCase(rst_rsmd.getColumnName(int_i)))
				{
					if (rst_rsmd.isNullable(int_i) == rst_rsmd.columnNoNulls)
						return true;
					else
						return false;
				}
			}
		}catch(Exception p_exp_e)
		{
			System.out.println("Error in prv_bln_isColValid()\n");
			p_exp_e.printStackTrace(); 
			return false;
		}
		return false;
	}

	public String pbl_str_getColumnName(String p_str_table_name,int p_col_index)
	{
		ResultSetMetaData rst_rsmd = (ResultSetMetaData)m_hst_rsmd.get(p_str_table_name.toUpperCase());
		if ( rst_rsmd == null )
			return "";
		try
		{
			return rst_rsmd.getColumnName(p_col_index);
		}
		catch(Exception p_exp_e)
		{
			System.out.println("Error in prv_bln_isColValid()\n");
			p_exp_e.printStackTrace(); 
		}
		return "";
	}

	public int pbl_int_getColumnType(String p_str_table_name,String p_str_col_name)
	{
		ResultSetMetaData rst_rsmd = (ResultSetMetaData)m_hst_rsmd.get(p_str_table_name.toUpperCase());
		if ( rst_rsmd == null )
				return -1;
		try{
			int int_count = rst_rsmd.getColumnCount();
			for (int int_i=1; int_i<=int_count; int_i++)
				if(p_str_col_name.equalsIgnoreCase(rst_rsmd.getColumnName(int_i)))
					return rst_rsmd.getColumnType(int_i);
		}catch(Exception p_exp_e)
		{
			System.out.println("Error in prv_bln_isColValid()\n");
			p_exp_e.printStackTrace(); 
			return -1;
		}
		return -1;
	}
		
	

	public int pbl_int_getColumnType(String p_str_table_name,int p_int_colIndex)
	{
		ResultSetMetaData rst_rsmd = (ResultSetMetaData)m_hst_rsmd.get(p_str_table_name.toUpperCase());
		if ( rst_rsmd == null )
			return -1;
		try{
			int int_count=rst_rsmd.getColumnCount();
			if(p_int_colIndex <= int_count && p_int_colIndex > 0)
				return rst_rsmd.getColumnType(p_int_colIndex);
			else
				return -1;		
		}catch(Exception p_exp_e)
		{
			System.out.println("Error in prv_bln_isColValid()\n");
			p_exp_e.printStackTrace(); 
			return -1;
		}
	}


public String pbl_str_getData(String p_str_table_name,String p_str_col_name)
	{	
		ResultSet rst_rs = (ResultSet)m_hst_rs.get(p_str_table_name.toUpperCase());
		if ( rst_rs == null )
			return null;
		try
		{
			
			int int_type=pbl_int_getColumnType(p_str_table_name,p_str_col_name);
			//System.out.println("Col Name = "+ p_str_col_name+"		type = "+ int_type + "		Val = "+ rst_rs.getString(p_str_col_name));
			String str_val = null;
			if (java.sql.Types.INTEGER == int_type ) str_val = (new Integer(rst_rs.getInt(p_str_col_name))).toString();
			else if (java.sql.Types.DATE == int_type || java.sql.Types.TIMESTAMP  == int_type ) str_val = rst_rs.getDate(p_str_col_name).toString();
			else if (java.sql.Types.FLOAT == int_type ) str_val = (new Float(rst_rs.getFloat(p_str_col_name))).toString();
			else if (java.sql.Types.DOUBLE == int_type ) str_val = (new Double(rst_rs.getDouble(p_str_col_name))).toString();
			else if (java.sql.Types.NUMERIC == int_type ) 
			{
				if ( (double)Math.abs(rst_rs.getDouble(p_str_col_name)) > (int)Math.abs(rst_rs.getInt(p_str_col_name)) )
					str_val = (new Double(rst_rs.getDouble(p_str_col_name))).toString();
				else
					str_val = (new Integer(rst_rs.getInt(p_str_col_name))).toString();
			}
			else str_val = rst_rs.getString(p_str_col_name);
			return str_val;
		}catch(Exception p_exo_e)
		{
			//System.out.println("Error in pbl_str_getData()\n");
			//p_exo_e.printStackTrace(); 
			return null;
		}
	}
public String pbl_str_getDataExt(String p_str_table_name,String p_str_col_name)
{	
	ResultSet rst_rs = (ResultSet)m_hst_rs.get(p_str_table_name.toUpperCase());
	if ( rst_rs == null )
		return null;
	try
	{
		
		int int_type=pbl_int_getColumnType(p_str_table_name,p_str_col_name);
		//System.out.println("Col Name = "+ p_str_col_name+"		type = "+ int_type + "		Val = "+ rst_rs.getString(p_str_col_name));
		String str_val = null;
		if (java.sql.Types.INTEGER == int_type ) str_val = (new Long(rst_rs.getLong(p_str_col_name))).toString();
		else if (java.sql.Types.INTEGER == int_type ) str_val = (new Long(rst_rs.getLong(p_str_col_name))).toString();
		else if (java.sql.Types.DATE == int_type || java.sql.Types.TIMESTAMP  == int_type ) str_val = rst_rs.getDate(p_str_col_name).toString();
		else if (java.sql.Types.FLOAT == int_type ) str_val = (new Float(rst_rs.getFloat(p_str_col_name))).toString();
		else if (java.sql.Types.DOUBLE == int_type ) str_val = (new Double(rst_rs.getDouble(p_str_col_name))).toString();
		else if (java.sql.Types.NUMERIC == int_type ) 
		{
			if ( (double)Math.abs(rst_rs.getDouble(p_str_col_name)) > (int)Math.abs(rst_rs.getInt(p_str_col_name)) )
				str_val = (new Double(rst_rs.getDouble(p_str_col_name))).toString();
			else
				str_val = (new Integer(rst_rs.getInt(p_str_col_name))).toString();
		}
		else str_val = rst_rs.getString(p_str_col_name);
		return str_val;
	}catch(Exception p_exo_e)
	{
		//System.out.println("Error in pbl_str_getData()\n");
		//p_exo_e.printStackTrace(); 
		return null;
	}
}



	
	public String pbl_str_getData(String p_str_table_name,int p_int_colIndex)
	{
		ResultSet rst_rs = (ResultSet)m_hst_rs.get(p_str_table_name.toUpperCase());
		if ( rst_rs == null )
			return null;
		try
		{
			ResultSetMetaData rst_rsmd = (ResultSetMetaData)m_hst_rsmd.get(p_str_table_name.toUpperCase());
			int int_count=rst_rsmd.getColumnCount();
			if(!(p_int_colIndex <= int_count && p_int_colIndex>0))
				return null;
			int int_type=pbl_int_getColumnType(p_str_table_name,p_int_colIndex);
			String str_val = null;
			if (java.sql.Types.INTEGER == int_type ) str_val = (new Integer(rst_rs.getInt(p_int_colIndex))).toString();
			else if (java.sql.Types.DATE == int_type || java.sql.Types.TIMESTAMP  == int_type ) str_val = rst_rs.getDate(p_int_colIndex).toString();
			else if (java.sql.Types.FLOAT == int_type ) str_val = (new Float(rst_rs.getFloat(p_int_colIndex))).toString();
			else if (java.sql.Types.DOUBLE == int_type ) str_val = (new Double(rst_rs.getDouble(p_int_colIndex))).toString();
			else if (java.sql.Types.NUMERIC == int_type ) 
			{
				if((double)rst_rs.getDouble(p_int_colIndex) > (int)rst_rs.getInt(p_int_colIndex))
					str_val = (new Double(rst_rs.getDouble(p_int_colIndex))).toString();
				else
					str_val = (new Integer(rst_rs.getInt(p_int_colIndex))).toString();
			}
			else str_val = rst_rs.getString(p_int_colIndex);
			return str_val;	
		}catch(Exception p_exp_e)
		{
			//System.out.println("Error in pbl_str_getData()\n");
			//p_exp_e.printStackTrace(); 
			return null;
		}
	}
	
	
	public String pbl_str_getData_str(String p_str_table_name,String p_str_col_name)  // 2019-12-05 by N
	{	
		ResultSet rst_rs = (ResultSet)m_hst_rs.get(p_str_table_name.toUpperCase());
		if ( rst_rs == null )
			return null;
		try
		{			
			String str_val = null;
			str_val = rst_rs.getString(p_str_col_name);
			return str_val;
		}catch(Exception p_exo_e)
		{			
			p_exo_e.printStackTrace(); 
			return null;
		}
	}

	
	public String pbl_str_getData_str(String p_str_table_name,int p_int_colIndex)
	{
		ResultSet rst_rs = (ResultSet)m_hst_rs.get(p_str_table_name.toUpperCase());
		if ( rst_rs == null )
			return null;
		try
		{

			String str_val = null;

				str_val = rst_rs.getString(p_int_colIndex);
			return str_val;	
		}catch(Exception p_exp_e)
		{
			
			return null;
		}
	}
	
	public String pbl_str_getColName(String p_str_table_name,int p_int_colIndex)
	{
		ResultSet rst_rs = (ResultSet)m_hst_rs.get(p_str_table_name.toUpperCase());
		if ( rst_rs == null )
			return "";
		try
		{
			ResultSetMetaData rst_rsmd = (ResultSetMetaData)m_hst_rsmd.get(p_str_table_name.toUpperCase());
			int int_count=rst_rsmd.getColumnCount();
			if(!(p_int_colIndex <= int_count && p_int_colIndex>0))
				return "";
			
			return rst_rsmd.getColumnName(p_int_colIndex).toUpperCase();
				
		}catch(Exception p_exp_e)
		{
			System.out.println("Error in pbl_str_getColName() \n");
			p_exp_e.printStackTrace(); 
			return "";
		}
	}
	
	public int pbl_int_getTotalCols(String p_str_table_name)
	{
		ResultSet rst_rs = (ResultSet)m_hst_rs.get(p_str_table_name.toUpperCase());
		if ( rst_rs == null )
			return 0;
		try
		{
			ResultSetMetaData rst_rsmd = (ResultSetMetaData)m_hst_rsmd.get(p_str_table_name.toUpperCase());
			int int_count=rst_rsmd.getColumnCount();
			return int_count;	
		}catch(Exception p_exp_e)
		{
			System.out.println("Error in pbl_str_getData()\n");
			p_exp_e.printStackTrace(); 
			return 0;
		}
	}

	private boolean prv_bln_selfPopulate(String p_str_arr_names[])
	{
		if(p_str_arr_names==null || p_str_arr_names.length==0)
		 	return false;
		System.out.println("In self populate  ");
		try
		{	
			for (int i= 0 ; i < p_str_arr_names.length; i++)
			{
				String m_str_qry="select * from "+p_str_arr_names[i];
				System.out.println(m_str_qry);
				if(!pbl_bln_addNewTable(p_str_arr_names[i],m_str_qry))
					return false;
			}
		}
		catch(Exception p_exp_e)	
		{
			System.out.println("Error in prv_bln_setDataInResultSets()\n");
			p_exp_e.printStackTrace();
			return false;
		}
		return true;
	}
			
	public boolean pbl_bln_StartTransaction()
	{
		try{				
			m_con_Connection = track(DB.createConnection(false, Connection.TRANSACTION_READ_COMMITTED));
			if (null != m_con_Connection)
			{
				System.out.println("Transaction Started................");
				m_stm_Statement = m_con_Connection.createStatement();
				return true;
			}else
			{
				System.out.println("Transaction NOT Started ...........");
				return false;
			}
		}catch(Exception p_obj_exp){
			System.out.println("Exception @ StartTransaction()");
			p_obj_exp.printStackTrace();
			return false;
		}
	}
	
	public boolean pbl_bln_StartTransaction2()
	{
		try
		{				
			m_con_Connection = track(DB.createConnection(false, Connection.TRANSACTION_READ_UNCOMMITTED));
			if (null != m_con_Connection)
			{
				System.out.println("Transaction Started................");
				m_stm_Statement = m_con_Connection.createStatement();
				return true;
			}else
			{
				System.out.println("Transaction NOT Started ...........");
				return false;
			}
		}catch(Exception p_obj_exp)
		{
			System.out.println("Exception @ StartTransaction()");
			p_obj_exp.printStackTrace();
			return false;
		}
	}		

	public boolean pbl_bln_AddToTransaction(String p_str_Query)
	{
		System.out.println("In pbl_bln_AddToTransaction().......\n query = "+p_str_Query);
		if (null == p_str_Query || p_str_Query.trim().equals(""))
		{
			System.out.println("Query is Null.....");
			return false;
		}else if(null == m_con_Connection || null == m_stm_Statement)
		{
			System.out.println("Transaction Not Started....");
			return false;
		}else
		{
			try{
				m_stm_Statement.executeUpdate(p_str_Query);
				return true;
			}catch(Exception p_obj_exp)
			{
				System.out.println("Exception @  Document.AddToTransaction()");
				p_obj_exp.printStackTrace();
				return false;
			}
		}
	} 

	public boolean pbl_bln_CommitTransaction()
	{
		if (null == m_con_Connection)
		{
			System.out.println("Transaction Not Started...........");
			return false;
		}
		try
		{
			m_con_Connection.commit();
			if(null != m_stm_Statement)
				m_stm_Statement.close();
			try
			{
				if(null != m_cstm_Statement)
					m_cstm_Statement.close();
			}
			catch(Exception Ex)
			{Ex.printStackTrace();}
			m_con_Connection.close();
			System.out.println("Transactions Committed Successfully ");
			return true;
		}catch(Exception p_obj_exp)
		{
			System.out.println("Exception @  Document.CommitTransaction()");
			p_obj_exp.printStackTrace();
			return false;
		}
	}
	
	public boolean pbl_bln_RollbackTransaction()
	{
		if (null == m_con_Connection)
		{
			System.out.println("Transaction Not Started");
			return false;
		}
		try
		{
			m_con_Connection.rollback();
			if(null != m_stm_Statement)
				m_stm_Statement.close();
			m_con_Connection.close();
			System.out.println("Rollback Failure................");
			return true;
		}catch(Exception p_obj_exp)
		{
			System.out.println("Exception @  Document.CommitTransaction()");
			p_obj_exp.printStackTrace();
			return false;
		}
	}

	public boolean pbl_bln_StartTransaction(boolean p_bln_isForPreparedStatement)
	{
		try
		{				
			m_con_Connection = track(DB.createConnection(false, Connection.TRANSACTION_READ_COMMITTED));
			m_con_Connection.setAutoCommit(false);	
			if (null != m_con_Connection)
			{
				System.out.println("Transaction Started................");
				m_stm_Statement = m_con_Connection.createStatement();
				return true;
			}else
			{
				System.out.println("Transaction NOT Started ...........");
				return false;
			}
		}catch(Exception p_obj_exp)
		{
			System.out.println("Exception @ StartTransaction()");
			p_obj_exp.printStackTrace();
			return false;
		}
	}

	public boolean pbl_bln_AddToTransaction(String p_str_Query,ArrayList p_al_ArrayList)
	{
		System.out.println("In pbl_bln_AddToTransaction().......\n query = "+p_str_Query);
		if (null == p_str_Query || p_str_Query.trim().equals(""))
		{
			System.out.println("Query is Null.....");
			return false;
		}
		else if(null == m_con_Connection )
		{
			System.out.println("Transaction Not Started....");
			return false;
		}
		else
		{
			try{
				
				PreparedStatement pstm_s=m_con_Connection.prepareStatement(p_str_Query);
				pstm_s.clearParameters();
				for (int i=0; i < p_al_ArrayList.size(); i++)
				{
					System.out.println(i+1 + " =====================  " +p_al_ArrayList.get(i).toString() );
					pstm_s.setString(i+1,p_al_ArrayList.get(i).toString());
				}
				pstm_s.executeUpdate();
				pstm_s.close();
				return true;
			}catch(Exception p_obj_exp){
				System.out.println("Exception @  Document.AddToTransaction()");
				p_obj_exp.printStackTrace();
				return false;
			}
		}
	} 
		
	public boolean pbl_bln_CommitTransaction(boolean p_bln_isForPreparedStatement)
	{
		if (null == m_con_Connection)
		{
			System.out.println("Transaction Not Started...........");
			return false;
		}
		try
		{
			m_con_Connection.commit();
			if(null != m_stm_Statement)
				m_stm_Statement.close();
			m_con_Connection.close();
			System.out.println("Transactions Committed Successfully ");
			return true;
		}catch(Exception p_obj_exp)
		{
			System.out.println("Exception @  Document.CommitTransaction()");
			p_obj_exp.printStackTrace();
			return false;
		}
	}
	
	public boolean pbl_bln_RollbackTransaction(boolean p_bln_isForPreparedStatement)
	{
		if (null == m_con_Connection)
		{
			System.out.println("Transaction Not Started");
			return false;
		}
		try
		{
			m_con_Connection.rollback();
			if(null != m_stm_Statement)
				m_stm_Statement.close();
			m_con_Connection.close();
			System.out.println("Rollback Failure................");
			return true;
		}catch(Exception p_obj_exp)
		{
			System.out.println("Exception @  Document.CommitTransaction()");
			p_obj_exp.printStackTrace();
			return false;
		}
	}
}

/*
return type int and their int values and meanings
 ARRAY 			2003 
 BIGINT 		-5 
 BINARY 		-2 
 BIT 			-7 
 BLOB 			2004 
 BOOLEAN 		16 
 CHAR 			1 
 CLOB 			2005 
 DATALINK 		70 
 DATE 			91 
 DECIMAL 		3 
 DISTINCT 		2001 
 DOUBLE 		8 
 FLOAT 			6 
 INTEGER 		4 
 JAVA_OBJECT 	2000 
 LONGVARBINARY 	-4 
 LONGVARCHAR 	-1 
 NULL 			0 
 NUMERIC 		2 
 OTHER 			1111 
 REAL 			7 
 REF 			2006 
 SMALLINT 		5 
 STRUCT 		2002 
 TIME 			92 
 TIMESTAMP 		93 
 TINYINT 		-6 
 VARBINARY 		-3 
 VARCHAR 		12 
*/
