package de.medizininformatikinitiative.medgraph.tools.bzkf_aml;

import de.medizininformatikinitiative.medgraph.DI;
import de.medizininformatikinitiative.medgraph.common.CSVReader;
import de.medizininformatikinitiative.medgraph.common.db.ConnectionConfigurationService;
import de.medizininformatikinitiative.medgraph.common.db.DatabaseConnection;
import de.medizininformatikinitiative.medgraph.searchengine.algorithm.querymanagement.SubstanceQueryRefiner;
import de.medizininformatikinitiative.medgraph.searchengine.db.Database;
import de.medizininformatikinitiative.medgraph.searchengine.db.Neo4jCypherDatabase;
import de.medizininformatikinitiative.medgraph.searchengine.model.identifiable.Code;
import de.medizininformatikinitiative.medgraph.searchengine.model.identifiable.DetailedSubstance;
import de.medizininformatikinitiative.medgraph.searchengine.model.identifiable.Substance;
import de.medizininformatikinitiative.medgraph.searchengine.model.identifier.OriginalIdentifier;
import de.medizininformatikinitiative.medgraph.searchengine.model.matchingobject.MatchingObject;
import de.medizininformatikinitiative.medgraph.searchengine.provider.Providers;
import org.neo4j.driver.Session;

import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Path;
import java.util.*;

/**
 * @author Markus Budeus
 */
public class MedicationSearch {

	public static void main(String[] args) throws IOException {
		ConnectionConfigurationService connService = DI.get(ConnectionConfigurationService.class);
		Path outFile = Path.of("result.csv");
		try (DatabaseConnection connection = connService.getConnectionConfiguration().createConnection();
		     Session session = connection.createSession();
		     CSVReader reader = CSVReader.open(Path.of("wirkstoff.csv"));
		     BufferedWriter writer = new BufferedWriter(new FileWriter(outFile.toFile()))) {

			MedicationSearch search = new MedicationSearch(session);
			writer.write("source;score;id;name;ASK;CAS;UNII;RXCUI\n");

			boolean firstLine = true;
			for (String[] line : reader.readAll()) {
				if (firstLine) {
					firstLine = false;
					continue;
				}
				String input = line[0];
				List<Candidate> candidates = search.getCandidates(input);

				writer.write(input+";;;;;;;\n");
				for (Candidate c: candidates) {
					writer.write(";"+c.toCsv()+"\n");
				}
			}

		}


	}

	private final SubstanceQueryRefiner sqr;
	private final Database database;

	public MedicationSearch(Session session) {
		sqr = new SubstanceQueryRefiner(Providers.getSubstanceSynonyms(session));
		database = new Neo4jCypherDatabase(session);
	}

	public List<Candidate> getCandidates(String substanceName) {
		SubstanceQueryRefiner.Result result = sqr.parse(
				new OriginalIdentifier<>(substanceName, OriginalIdentifier.Source.RAW_QUERY));
		List<MatchingObject<Substance>> resultObjects = new ArrayList<>(result.getSubstances());
		Comparator<MatchingObject<Substance>> comparator = Comparator.comparingDouble(MatchingObject::getScore);
		Comparator<MatchingObject<Substance>> comparator2 = comparator.reversed();
		resultObjects.sort(comparator2);
		List<Long> candidateIds = resultObjects.stream().map(MatchingObject::getObject).map(Substance::getId).toList();
		Set<DetailedSubstance> options = database.getDetailedSubstanceInfo(candidateIds);
		List<Candidate> resultList = new ArrayList<>(candidateIds.size());

		for (MatchingObject<Substance> subst : resultObjects) {
			Optional<DetailedSubstance> cOpt = options.stream().filter(s -> s.getId() == subst.getObject().getId())
			                                          .findAny();
			cOpt.ifPresent(detailedSubstance -> resultList.add(new Candidate(subst.getScore(), detailedSubstance)));
		}

		return resultList;
	}

	public record Candidate(
			double score,
			DetailedSubstance candidate
	) {

		public String toCsv() {
			char separator = ';';
			return String.valueOf(score)
					+ separator + candidate.getId()
					+ separator + candidate.getName()
					+ separator + codeOrEmpty("ASK")
					+ separator + codeOrEmpty("CAS")
					+ separator + codeOrEmpty("UNII")
					+ separator + codeOrEmpty("RXCUI");
		}

		private String codeOrEmpty(String system) {
			return candidate.getCodes()
			                .stream()
			                .filter(c -> system.equals(c.system()))
			                .findAny()
			                .map(Code::code)
			                .orElse("");
		}

	}

}
