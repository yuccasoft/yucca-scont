package com.yuccasoft.yuccascont.feature.contribute.action;

import com.yuccasoft.yuccascont.R;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class ContributionActionRepository {
    public List<ContributionAction> getActions() {
        List<ContributionAction> actions = new ArrayList<>();
        actions.add(action("TRAFFIC", R.string.action_traffic, R.drawable.ic_action_traffic, 10));
        actions.add(action("DISCOUNT", R.string.action_discount, R.drawable.ic_action_discount, 20));
        actions.add(action("INCIDENT", R.string.action_incident, R.drawable.ic_action_incident, 30));
        actions.add(action("WEATHER", R.string.action_weather, R.drawable.ic_action_weather, 40));
        actions.add(action("EVENT", R.string.action_event, R.drawable.ic_action_event, 50));
        actions.add(moreAction());
        return actions;
    }

    public List<ContributionAction> getAdditionalActions() {
        List<ContributionAction> actions = new ArrayList<>();
        actions.add(action("ROAD_CLOSURE", R.string.action_road_closure,
                R.drawable.ic_action_traffic, 10));
        actions.add(action("LOST_FOUND", R.string.action_lost_found,
                R.drawable.ic_action_incident, 20));
        actions.add(action("COMMUNITY", R.string.action_community,
                R.drawable.ic_action_event, 30));
        actions.add(action("PROMOTION", R.string.action_promotion,
                R.drawable.ic_action_discount, 40));
        return actions;
    }

    public List<ContributionAction> withFixedMoreAction(List<ContributionAction> catalog) {
        List<ContributionAction> actions = new ArrayList<>();
        if (catalog != null) {
            for (ContributionAction action : catalog) {
                if (action != null && !action.isMoreAction()) {
                    actions.add(action);
                }
            }
        }
        actions.sort(Comparator.comparingInt(ContributionAction::getSortOrder));
        actions.add(moreAction());
        return actions;
    }

    private ContributionAction action(String code, int title, int icon, int order) {
        return new ContributionAction(code, title, icon, true, false, order);
    }

    private ContributionAction moreAction() {
        return new ContributionAction("MORE", R.string.action_more,
                R.drawable.ic_action_more, true, true, Integer.MAX_VALUE);
    }
}