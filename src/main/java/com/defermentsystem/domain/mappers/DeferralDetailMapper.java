package com.defermentsystem.domain.mappers;

import java.sql.ResultSet;
import java.sql.SQLException;

import com.defermentsystem.domain.Deferral;

/**
 * Maps a deferral row joined with the readable names shown in the interface.
 * The query must provide the aliases S_First, S_Last, S_Email, L_First, L_Last, DL_First, DL_Last and Module_Name.
 */
public class DeferralDetailMapper extends DeferralMapper {

	@Override
	public Object mapRow(ResultSet rs, int rowNumber) throws SQLException {
		Deferral deferral = (Deferral) super.mapRow(rs, rowNumber);
		deferral.setStudentName(name(rs.getString("S_First"), rs.getString("S_Last")));
		deferral.setStudentEmail(rs.getString("S_Email"));
		deferral.setModuleName(rs.getString("Module_Name"));
		deferral.setLecturerName(name(rs.getString("L_First"), rs.getString("L_Last")));
		deferral.setDecisionLecturerName(name(rs.getString("DL_First"), rs.getString("DL_Last")));
		return deferral;
	}

	private static String name(String first, String last) {
		if (first == null && last == null) {
			return null;
		}
		return ((first == null ? "" : first) + " " + (last == null ? "" : last)).trim();
	}
}
