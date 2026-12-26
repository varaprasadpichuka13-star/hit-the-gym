# Trainer evidence notes

Checked 26 December 2026 against the supplied knowledge base v1 and published sources. Some NCBI pages presented a browser challenge. Indexed abstracts, full-text extracts and publisher pages were used. The tiers below describe confidence in principles, not formal evidence grades. No clinician or exercise professional has signed off on this implementation.

## Established principles

- S01–03. The [ACSM screening update](https://pubmed.ncbi.nlm.nih.gov/26473759/) considers activity, symptoms, known disease and intended intensity. [Mayo Clinic](https://www.mayoclinic.org/healthy-lifestyle/fitness/in-depth/weight-training/art-20045842) advises learning technique, warming up and stopping painful exercise. See also [AHA warning signs](https://www.heart.org/en/health-topics/heart-attack/warning-signs-of-a-heart-attack) and [CDC exertional illness signs](https://www.cdc.gov/niosh/rhabdo/about/). The app takes a conservative approach by withholding personal plans for any positive screen. It cannot provide clearance.
- T01, T03, T06. The [2026 ACSM overview](https://pubmed.ncbi.nlm.nih.gov/41843416/) and [full text](https://pmc.ncbi.nlm.nih.gov/articles/PMC12965823/) cover healthy adults in multiweek trials. Resistance training improves strength and muscle size. Heavier loading tends to favor maximal strength and volume matters for growth. The [network meta-analysis](https://pubmed.ncbi.nlm.nih.gov/37414459/) supports several effective prescriptions. [WHO](https://www.who.int/europe/news-room/fact-sheets/item/physical-activity/) includes aerobic activity and strengthening major muscles on at least two days a week as population goals. A brief plan can fall short of those goals.

## Findings with limits

- T03–05. [Training to failure](https://pubmed.ncbi.nlm.nih.gov/33497853/) is unnecessary for general progress. [Exercise order](https://pubmed.ncbi.nlm.nih.gov/32077380/) can favor strength in movements practised early. [Rest research](https://pmc.ncbi.nlm.nih.gov/articles/PMC11349676/) concerns hypertrophy and does not establish an exact countdown for an individual.
- EX01–07, T08. [Free weights and machines](https://pubmed.ncbi.nlm.nih.gov/37582807/) have task-specific effects. A substitute can work a similar pattern without matching the movement. [Split and full-body comparisons](https://pubmed.ncbi.nlm.nih.gov/38595233/) depend on comparable training volume. [ACE](https://www.acefitness.org/resources/everyone/exercise-library/) provides professional exercise examples. Written cues are original coaching descriptions. General sources do not validate each cue or substitution.
- A03. [NSCA transition guidance](https://www.nsca.com/about-us/position-statements/safe-return-to-training/) concerns athletes. Reduced work after inactivity is a precaution. The app’s gap threshold has no clinical validation.

## Coaching and software choices

T02–08 and A01–05 in Training.kt and TrainerAction.kt are implementation choices. They include the weekly cap, nonconsecutive beginner days, 1–3 sets, rep windows, rest estimates, a light return after a gap, and the two-exposure progression suggestion. [Historical ACSM progression guidance](https://pubmed.ncbi.nlm.nih.gov/19204579/) informs gradual increases. No percentage, maximum test or body-size formula is enforced. Scheduling fits estimated transitions and rest into a budget. Users may take longer, skip or stop. Estimates cannot predict individual recovery. Recheck the evidence, content, accessibility and safety with qualified reviewers before release.
