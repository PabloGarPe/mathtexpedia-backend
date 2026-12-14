package mathtexpedia.es.api.service.simulation;

import mathtexpedia.es.api.persistence.simulation.SimulationCandidate;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** Elige las preguntas de un simulacro al azar, repartidas entre los temas en proporción a las preguntas que tiene cada uno. */
final class SimulationSampler {

    private SimulationSampler() {
    }

    /**
     * @param count número de preguntas; debe ser {@code <= candidates.size()}
     * @return ids de pregunta mezclados
     */
    static List<Long> sample(List<SimulationCandidate> candidates, int count, Random random) {
        if (count > candidates.size())
            throw new IllegalArgumentException("count " + count + " exceeds candidates " + candidates.size());

        // El tema nulo (cuestionarios sin tema) es un grupo más
        Map<Long, List<Long>> byTopic = new LinkedHashMap<>();
        for (SimulationCandidate candidate : candidates)
            byTopic.computeIfAbsent(candidate.subjectUnitId(), key -> new ArrayList<>()).add(candidate.questionId());

        Map<Long, Integer> quota = allocate(byTopic, count);

        List<Long> picked = new ArrayList<>();
        byTopic.forEach((topic, questionIds) -> {
            List<Long> shuffled = new ArrayList<>(questionIds);
            java.util.Collections.shuffle(shuffled, random);
            picked.addAll(shuffled.subList(0, quota.get(topic)));
        });

        java.util.Collections.shuffle(picked, random);
        return picked;
    }

    /**
     * Reparte {@code count} entre los grupos en proporción a su tamaño (mayor resto). Ningún grupo recibe más de los que tiene
     * porque {@code count <= total} implica {@code ceil(count * size / total) <= size}.
     */
    static Map<Long, Integer> allocate(Map<Long, List<Long>> groups, int count) {
        int total = groups.values().stream().mapToInt(List::size).sum();

        Map<Long, Integer> quota = new HashMap<>();
        Map<Long, Long> remainder = new HashMap<>();
        int assigned = 0;
        for (Map.Entry<Long, List<Long>> group : groups.entrySet()) {
            long exact = (long) count * group.getValue().size();
            quota.put(group.getKey(), (int) (exact / total));
            remainder.put(group.getKey(), exact % total);
            assigned += (int) (exact / total);
        }

        List<Long> byRemainder = new ArrayList<>(groups.keySet());
        byRemainder.sort(Comparator.<Long>comparingLong(remainder::get).reversed()
                .thenComparing(Comparator.<Long>comparingInt(key -> groups.get(key).size()).reversed()));

        for (int i = 0; assigned < count; i++, assigned++)
            quota.merge(byRemainder.get(i), 1, Integer::sum);

        return quota;
    }
}
