package com.lesco.process.process.cm;

import java.io.PrintStream;

public class cls_OutCome
{
  private int m_int_UnitsToBeBilled = 0;
  private int[] m_int_arr_ErrorCode = new int[5];
  private int m_int_Top = -1;

  public cls_OutCome()
  {
    this.m_int_UnitsToBeBilled = 0;
    this.m_int_arr_ErrorCode[0] = 0;
    this.m_int_arr_ErrorCode[1] = 0;
    this.m_int_arr_ErrorCode[2] = 0;
    this.m_int_arr_ErrorCode[3] = 0;
    this.m_int_arr_ErrorCode[4] = 0;
    this.m_int_Top = -1;
  }

  public int pbl_int_getUnitsToBeBilled()
  {
    return this.m_int_UnitsToBeBilled;
  }

  public int[] pbl_int_getError() {
    return this.m_int_arr_ErrorCode;
  }

  public void pbl_vid_setUnitsToBeBilled(int paramInt)
  {
    this.m_int_UnitsToBeBilled = paramInt;
  }

  public void pbl_vid_setError(int paramInt)
  {
    if (this.m_int_Top <= 3)
      this.m_int_arr_ErrorCode[(++this.m_int_Top)] = paramInt;
    else
      System.out.println("Error Array out of bound");
  }

  private String prv_str_getErrorstoString() {
    String str = "";
    for (int i = 0; i < 5; i++)
    {
      if (this.m_int_arr_ErrorCode[i] == 0) break;
      str = str + this.m_int_arr_ErrorCode[i] + "\n";
    }
    return str;
  }

  public String toString()
  {
    return "Units to be billed = " + pbl_int_getUnitsToBeBilled() + "\nErrors:\n" + prv_str_getErrorstoString();
  }
}

