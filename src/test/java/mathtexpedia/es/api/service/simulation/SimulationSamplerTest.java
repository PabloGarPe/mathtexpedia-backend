package mathtexpedia.es.api.service.simulation;

import mathtexpedia.es.api.persistence.simulation.SimulationCandidate;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class SimulationSamplerTest {

    private static List<SimulationCandidate> candidates(Long unit, int from, int count) {
        List<SimulationCandidate> list = new ArrayList<>();
        for (int i = 0; i < count; i++)
            list.add(new SimulationCandidate(from + i, unit));
        return list;
    }

    private static Map<Long, Long> perTopic(List<Long> picked, List<SimulationCandidate> all) {
        Map<Long, Long> topicOf = all.stream().collect(Collectors.toMap(c -> c.questionId(), c -> c.subjectUnitId() == null ? -1L : c.subjectUnitId()));
        return picked.stream().collect(Collectors.groupingBy(topicOf::get, Collectors.counting()));
    }

    @Test
    void splitsProportionallyToEachTopicSize() {
        List<SimulationCandidate> all = new ArrayList<>();
        all.addAll(candidates(1L, 100, 60));
        all.addAll(candidates(2L, 200, 30));
        all.addAll(candidates(3L, 300, 10));

        List<Long> picked = SimulationSampler.sample(all, 20, new Random(1));

        assertEquals(20, picked.size());
        assertEquals(20, new HashSet<>(picked).size());
        assertEquals(Map.of(1L, 12L, 2L, 6L, 3L, 2L), perTopic(picked, all));
    }

    @Test
    void remaindersGoToTheLargestFractionsAndTotalsAlwaysMatch() {
        List<SimulationCandidate> all = new ArrayList<>();
        all.addAll(candidates(1L, 100, 7));
        all.addAll(candidates(2L, 200, 7));
        all.addAll(candidates(null, 300, 7));

        for (int count = 10; count <= 21; count++) {
            List<Long> picked = SimulationSampler.sample(all, count, new Random(count));
            assertEquals(count, picked.size());
            assertEquals(count, new HashSet<>(picked).size());
            perTopic(picked, all).values().forEach(n -> assertTrue(n <= 7));
        }
    }

    @Test
    void neverAsksATopicForMoreThanItHasAndTakesEverythingWhenCountEqualsPool() {
        List<SimulationCandidate> all = new ArrayList<>();
        all.addAll(candidates(1L, 100, 12));
        all.addAll(candidates(2L, 200, 1));

        assertEquals(13, SimulationSampler.sample(all, 13, new Random(3)).size());
        assertEquals(Map.of(1L, 9L, 2L, 1L), perTopic(SimulationSampler.sample(all, 10, new Random(3)), all));
    }

    @Test
    void rejectsMoreQuestionsThanCandidates() {
        assertThrows(IllegalArgumentException.class, () -> SimulationSampler.sample(candidates(1L, 1, 5), 6, new Random()));
    }
}
