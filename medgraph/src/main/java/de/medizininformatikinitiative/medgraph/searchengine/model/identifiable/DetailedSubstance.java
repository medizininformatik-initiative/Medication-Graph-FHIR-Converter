package de.medizininformatikinitiative.medgraph.searchengine.model.identifiable;

import java.util.*;

/**
 * A more detailed version of {@link Substance}, containing known substance codes.
 *
 * @author Markus Budeus
 */
public class DetailedSubstance extends Substance {

	private final Set<Code> codes;

	public DetailedSubstance(long mmiId, String name, Collection<Code> codes) {
		super(mmiId, name);
		this.codes = new HashSet<>(codes);
	}

	public Set<Code> getCodes() {
		return codes;
	}

	@Override
	public boolean equals(Object o) {
		if (o == null || getClass() != o.getClass()) return false;
		if (!super.equals(o)) return false;
		DetailedSubstance that = (DetailedSubstance) o;
		return Objects.equals(codes, that.codes);
	}

	@Override
	public int hashCode() {
		return Objects.hash(super.hashCode(), codes);
	}
}
