package vn.botnhacviec.planner.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.planner.constants.PlannerFeature;
import vn.botnhacviec.planner.domain.Turn;
import vn.botnhacviec.planner.service.AgendaPlannerService;
import vn.botnhacviec.planner.service.FinancePlannerService;
import vn.botnhacviec.planner.service.HomePlannerService;
import vn.botnhacviec.planner.service.PlannerDispatchService;
import vn.botnhacviec.planner.service.ProjectPlannerService;
import vn.botnhacviec.planner.service.RosterPlannerService;
import vn.botnhacviec.planner.service.TeamPlannerService;

@Service
public class PlannerDispatchServiceImpl implements PlannerDispatchService {

    private final AgendaPlannerService agenda;
    private final ProjectPlannerService projects;
    private final FinancePlannerService finances;
    private final HomePlannerService home;
    private final RosterPlannerService rosters;
    private final TeamPlannerService teams;

    public PlannerDispatchServiceImpl(AgendaPlannerService agenda, ProjectPlannerService projects,
            FinancePlannerService finances, HomePlannerService home, RosterPlannerService rosters, TeamPlannerService teams) {
        this.agenda = agenda;
        this.projects = projects;
        this.finances = finances;
        this.home = home;
        this.rosters = rosters;
        this.teams = teams;
    }

    @Override
    public String execute(Turn t) {
        if(t.id<=PlannerFeature.OVERDUE) return agenda.handle(t);
        if(t.id<=PlannerFeature.WORKLOAD) return projects.handle(t);
        if(t.id<=PlannerFeature.CLOSE_MONTH) return finances.handle(t);
        if(t.id<=PlannerFeature.LUGGAGE) return home.handle(t);
        if(t.id<=PlannerFeature.SHIFT_QUEUE) return rosters.handle(t);
        return teams.handle(t);
    }
}
