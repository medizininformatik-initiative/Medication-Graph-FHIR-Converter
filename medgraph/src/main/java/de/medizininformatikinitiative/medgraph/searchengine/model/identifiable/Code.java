package de.medizininformatikinitiative.medgraph.searchengine.model.identifiable;

/**
 * Represents a terminological code.
 *
 * @author Markus Budeus
 */
public record Code(
		String system,
		String code
) {}
