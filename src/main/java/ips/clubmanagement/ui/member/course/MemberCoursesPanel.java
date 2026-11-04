package ips.clubmanagement.ui.member.course;

import ips.clubmanagement.model.entity.Member;
import ips.clubmanagement.ui.course.CoursesPanel;
import ips.clubmanagement.ui.member.MemberPanel;

public class MemberCoursesPanel extends CoursesPanel<Member> {

    public MemberCoursesPanel(MemberPanel parent) {
        super(parent, true);
    }

    @Override
    public String getScreenTitle() {
        return "Consultar cursillos";
    }
}
