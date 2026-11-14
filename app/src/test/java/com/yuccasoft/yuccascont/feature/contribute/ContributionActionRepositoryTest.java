package com.yuccasoft.yuccascont.feature.contribute;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.yuccasoft.yuccascont.feature.contribute.action.ContributionAction;
import com.yuccasoft.yuccascont.feature.contribute.action.ContributionActionRepository;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

public class ContributionActionRepositoryTest {
    private final ContributionActionRepository repository = new ContributionActionRepository();

    @Test
    public void defaultCatalogEndsWithOneMoreAction() {
        List<ContributionAction> actions = repository.getActions();

        assertEquals(6, actions.size());
        assertTrue(actions.get(actions.size() - 1).isMoreAction());
        assertEquals("MORE", actions.get(actions.size() - 1).getCode());
    }

    @Test
    public void dynamicCatalogKeepsMoreLastAndDoesNotDuplicateIt() {
        List<ContributionAction> catalog = new ArrayList<>(repository.getActions());
        catalog.add(new ContributionAction("ROAD", 1, 1, true, false, 55));

        List<ContributionAction> normalized = repository.withFixedMoreAction(catalog);

        assertEquals(7, normalized.size());
        assertEquals("ROAD", normalized.get(5).getCode());
        assertTrue(normalized.get(6).isMoreAction());
    }
}