package edu.athenaeum.library.config;

import edu.athenaeum.library.model.*;
import edu.athenaeum.library.repository.BookRepository;
import edu.athenaeum.library.repository.LoanRepository;
import edu.athenaeum.library.repository.MemberRepository;
import edu.athenaeum.library.repository.ReservationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final MemberRepository memberRepository;
    private final BookRepository bookRepository;
    private final LoanRepository loanRepository;
    private final ReservationRepository reservationRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(MemberRepository memberRepository,
                           BookRepository bookRepository,
                           LoanRepository loanRepository,
                           ReservationRepository reservationRepository,
                           PasswordEncoder passwordEncoder) {
        this.memberRepository = memberRepository;
        this.bookRepository = bookRepository;
        this.loanRepository = loanRepository;
        this.reservationRepository = reservationRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (memberRepository.count() > 0 || bookRepository.count() > 0) {
            return;
        }

        log.info("Seeding CYPERS KNOWLEDGE HUB public library database with initial records...");
        LocalDate today = LocalDate.now();

        // Seed Librarians & Members
        Member eleanor = new Member("LIB-001", "Shujaat Ahmed", "librarian@cypersknowledgehub.org",
                passwordEncoder.encode("librarian123"), "+92 300 1234567", "Public Library",
                Role.LIBRARIAN, true, today.minusYears(4));

        Member marcus = new Member("LIB-002", "Ayesha Malik", "ayesha.malik@cypersknowledgehub.org",
                passwordEncoder.encode("librarian123"), "+92 300 7654321", "Archives & Special Collections",
                Role.LIBRARIAN, true, today.minusYears(2));

        Member claire = new Member("PUB-2026-101", "Ayan Khan", "ayan.khan@cypersknowledgehub.org",
                passwordEncoder.encode("member123"), "+92 321 4821910", "Computer Science",
                Role.MEMBER, true, today.minusMonths(14));

        Member daniel = new Member("PUB-2026-102", "Hamza Raza", "hamza.raza@cypersknowledgehub.org",
                passwordEncoder.encode("member123"), "+92 333 8890671", "Economics",
                Role.MEMBER, true, today.minusMonths(11));

        Member sofia = new Member("PUB-2026-103", "Zoya Sheikh", "zoya.sheikh@cypersknowledgehub.org",
                passwordEncoder.encode("member123"), "+92 345 5632218", "Urdu Literature",
                Role.MEMBER, true, today.minusMonths(9));

        Member james = new Member("PUB-2026-104", "Bilal Javed", "bilal.javed@cypersknowledgehub.org",
                passwordEncoder.encode("member123"), "+92 301 4419237", "Pakistani History",
                Role.MEMBER, true, today.minusMonths(8));

        Member amara = new Member("PUB-2026-105", "Maryam Hassan", "maryam.hassan@cypersknowledgehub.org",
                passwordEncoder.encode("member123"), "+92 335 9045214", "Pure Mathematics",
                Role.MEMBER, true, today.minusMonths(6));

        Member lucas = new Member("PUB-2026-106", "Usman Tariq", "usman.tariq@cypersknowledgehub.org",
                passwordEncoder.encode("member123"), "+92 311 2271456", "Philosophy",
                Role.MEMBER, false, today.minusMonths(18));

        memberRepository.saveAll(List.of(eleanor, marcus, claire, daniel, sofia, james, amara, lucas));

        // Seed Public Book Collection (16 curated titles across 8 disciplines)
        Book ddia = new Book("978-1449373320", "Designing Data-Intensive Applications", "Martin Kleppmann",
                "Computer Science", "O'Reilly Media", 2017, "CS-204-A", 616, "1st Edition",
                "An authoritative guide to the principles and trade-offs behind reliable, scalable, and maintainable distributed data systems, covering replication, partitioning, transactions, and stream processing.",
                3, 0, "#0f2238");

        Book introAlgos = new Book("978-0262046305", "Introduction to Algorithms", "Thomas H. Cormen, et al.",
                "Computer Science", "MIT Press", 2022, "CS-101-B", 1312, "4th Edition",
                "A comprehensive textbook covering modern algorithm design and analysis, from divide-and-conquer and dynamic programming to graph theory, NP-completeness, and randomized methods.",
                4, 2, "#1c3554");

        Book cleanArch = new Book("978-0134494166", "Clean Architecture", "Robert C. Martin",
                "Computer Science", "Pearson", 2017, "CS-310-C", 432, "1st Edition",
                "A practical study of software structure and design boundaries that keep complex systems flexible, testable, and resilient across changing frameworks and requirements.",
                2, 1, "#214663");

        Book sicp = new Book("978-0262510875", "Structure and Interpretation of Computer Programs", "Harold Abelson & Gerald Jay Sussman",
                "Computer Science", "MIT Press", 1996, "CS-112-A", 657, "2nd Edition",
                "The classic foundational text on computational thinking, abstraction, recursion, state modeling, and metacircular evaluators.",
                2, 2, "#173152");

        Book capital = new Book("978-0674430006", "Capital in the Twenty-First Century", "Thomas Piketty",
                "Economics", "Harvard University Press", 2014, "EC-402-A", 696, "1st Edition",
                "A landmark empirical investigation of wealth concentration and income inequality across Europe and North America over the past two centuries.",
                2, 0, "#5c2c2c");

        Book wealthNations = new Book("978-0553585971", "The Wealth of Nations", "Adam Smith",
                "Economics", "Bantam Classics", 2003, "EC-101-A", 1231, "Annotated Edition",
                "The seminal eighteenth-century treatise analyzing division of labor, market coordination, productivity, and the economic foundations of modern societies.",
                3, 2, "#6e4c1e");

        Book silkRoads = new Book("978-1101912379", "The Silk Roads: A New History of the World", "Peter Frankopan",
                "History", "Vintage Books", 2017, "HI-215-B", 672, "Reprint",
                "A sweeping global history reframing the rise of empires, trade networks, religions, and scientific exchange along the crossroads of Eurasia.",
                3, 1, "#7c5c26");

        Book declineFall = new Book("978-0140433937", "The History of the Decline and Fall of the Roman Empire", "Edward Gibbon",
                "History", "Penguin Classics", 1995, "HI-104-A", 864, "Abridged Edition",
                "Gibbon's monumental narrative of Roman political transformation, civic culture, and late antiquity across the Mediterranean world.",
                2, 2, "#4a3228");

        Book odyssey = new Book("978-0393089059", "The Odyssey", "Homer (trans. Emily Wilson)",
                "Literature", "W. W. Norton & Company", 2017, "LT-102-A", 592, "1st Translation",
                "A crisp, propulsive contemporary English verse translation of Homer's ancient epic exploring memory, homecoming, hospitality, and resilience.",
                3, 2, "#2f4f4f");

        Book invisibleCities = new Book("978-0156453806", "Invisible Cities", "Italo Calvino",
                "Literature", "Harvest Books", 1978, "LT-318-C", 165, "Paperback",
                "An imaginative dialogue between Marco Polo and Kublai Khan depicting poetic, philosophical visions of fifty-five invented cities.",
                1, 0, "#3b4c5e");

        Book meditations = new Book("978-0812968255", "Meditations", "Marcus Aurelius",
                "Philosophy", "Modern Library", 2002, "PH-110-A", 254, "New Translation",
                "Personal reflections of the Roman emperor on duty, composure, mortality, and rational virtue composed during campaigns along the Danube frontier.",
                3, 2, "#4f3e2d");

        Book structureSci = new Book("978-0226458120", "The Structure of Scientific Revolutions", "Thomas S. Kuhn",
                "Philosophy", "University of Chicago Press", 2012, "PH-305-B", 264, "50th Anniversary",
                "A transformative work in the philosophy and history of science introducing the concepts of normal science, anomalies, and paradigm shifts.",
                2, 1, "#2a3b4c");

        Book cosmos = new Book("978-0345539434", "Cosmos", "Carl Sagan",
                "Sciences", "Ballantine Books", 2013, "SC-108-A", 432, "Reissue",
                "An enduring journey through fifteen billion years of cosmic evolution, linking astrophysics, biology, and human curiosity.",
                3, 2, "#193047");

        Book originSpecies = new Book("978-0451529060", "On the Origin of Species", "Charles Darwin",
                "Sciences", "Signet Classics", 2003, "SC-220-B", 576, "150th Anniversary",
                "Darwin's foundational account of evolution by natural selection, presenting evidence from comparative anatomy, geology, and biogeography.",
                2, 2, "#284b3e");

        Book princMath = new Book("978-0387984032", "Linear Algebra Done Right", "Sheldon Axler",
                "Mathematics", "Springer", 2015, "MA-201-A", 340, "3rd Edition",
                "A lucid, proof-based treatment of finite-dimensional vector spaces emphasizing linear maps, eigenvalues, and inner product spaces.",
                3, 1, "#1e3a5f");

        Book waysSeeing = new Book("978-0140135152", "Ways of Seeing", "John Berger",
                "Art & Architecture", "Penguin Books", 1972, "AR-115-A", 176, "Classic Edition",
                "Seven provocative essays examining how art history, photography, and visual media shape cultural perception and meaning.",
                2, 1, "#6b3e26");

        bookRepository.saveAll(List.of(
                ddia, introAlgos, cleanArch, sicp,
                capital, wealthNations, silkRoads, declineFall,
                odyssey, invisibleCities, meditations, structureSci,
                cosmos, originSpecies, princMath, waysSeeing
        ));

        // Active Loans (note: 3 intentionally overdue relative to today so overdue tracking is live)
        Loan l1 = new Loan(ddia, claire, today.minusDays(21), today.minusDays(7), null,
                LoanStatus.ACTIVE, 0, "Seminar research copy");
        Loan l2 = new Loan(ddia, daniel, today.minusDays(10), today.plusDays(4), null,
                LoanStatus.ACTIVE, 0, null);
        Loan l3 = new Loan(ddia, amara, today.minusDays(5), today.plusDays(9), null,
                LoanStatus.ACTIVE, 0, "Distributed systems lab");

        Loan l4 = new Loan(capital, james, today.minusDays(26), today.minusDays(12), null,
                LoanStatus.ACTIVE, 1, "Extended thesis reference");
        Loan l5 = new Loan(capital, sofia, today.minusDays(8), today.plusDays(6), null,
                LoanStatus.ACTIVE, 0, null);

        Loan l6 = new Loan(invisibleCities, daniel, today.minusDays(18), today.minusDays(4), null,
                LoanStatus.ACTIVE, 0, "Reading group selection");

        Loan l7 = new Loan(introAlgos, claire, today.minusDays(3), today.plusDays(11), null,
                LoanStatus.ACTIVE, 0, null);
        Loan l8 = new Loan(introAlgos, amara, today.minusDays(12), today.plusDays(2), null,
                LoanStatus.ACTIVE, 0, "Midterm prep");

        Loan l9 = new Loan(cleanArch, sofia, today.minusDays(6), today.plusDays(8), null,
                LoanStatus.ACTIVE, 0, null);
        Loan l10 = new Loan(silkRoads, james, today.minusDays(11), today.plusDays(3), null,
                LoanStatus.ACTIVE, 0, null);
        Loan l11 = new Loan(silkRoads, claire, today.minusDays(4), today.plusDays(10), null,
                LoanStatus.ACTIVE, 0, null);
        Loan l12 = new Loan(wealthNations, daniel, today.minusDays(7), today.plusDays(7), null,
                LoanStatus.ACTIVE, 0, null);
        Loan l13 = new Loan(odyssey, sofia, today.minusDays(9), today.plusDays(5), null,
                LoanStatus.ACTIVE, 0, null);
        Loan l14 = new Loan(meditations, james, today.minusDays(5), today.plusDays(9), null,
                LoanStatus.ACTIVE, 0, null);
        Loan l15 = new Loan(structureSci, claire, today.minusDays(13), today.plusDays(1), null,
                LoanStatus.ACTIVE, 0, null);
        Loan l16 = new Loan(cosmos, amara, today.minusDays(4), today.plusDays(10), null,
                LoanStatus.ACTIVE, 0, null);
        Loan l17 = new Loan(princMath, claire, today.minusDays(6), today.plusDays(8), null,
                LoanStatus.ACTIVE, 0, null);
        Loan l18 = new Loan(princMath, amara, today.minusDays(9), today.plusDays(5), null,
                LoanStatus.ACTIVE, 0, null);
        Loan l19 = new Loan(waysSeeing, sofia, today.minusDays(2), today.plusDays(12), null,
                LoanStatus.ACTIVE, 0, null);

        // Returned Borrowing History
        Loan h1 = new Loan(sicp, claire, today.minusDays(45), today.minusDays(31), today.minusDays(33),
                LoanStatus.RETURNED, 0, "Returned on time");
        Loan h2 = new Loan(meditations, claire, today.minusDays(72), today.minusDays(58), today.minusDays(55),
                LoanStatus.RETURNED, 1, "Returned slightly after renewal");
        Loan h3 = new Loan(cosmos, daniel, today.minusDays(39), today.minusDays(25), today.minusDays(26),
                LoanStatus.RETURNED, 0, null);
        Loan h4 = new Loan(declineFall, james, today.minusDays(50), today.minusDays(36), today.minusDays(36),
                LoanStatus.RETURNED, 0, null);
        Loan h5 = new Loan(originSpecies, amara, today.minusDays(60), today.minusDays(46), today.minusDays(49),
                LoanStatus.RETURNED, 0, null);
        Loan h6 = new Loan(odyssey, claire, today.minusDays(92), today.minusDays(78), today.minusDays(80),
                LoanStatus.RETURNED, 0, null);

        loanRepository.saveAll(List.of(
                l1, l2, l3, l4, l5, l6, l7, l8, l9, l10, l11, l12, l13, l14, l15, l16, l17, l18, l19,
                h1, h2, h3, h4, h5, h6
        ));

        // Reservations on checked-out titles
        Reservation r1 = new Reservation(ddia, sofia, LocalDateTime.now().minusDays(4), null, ReservationStatus.WAITING);
        Reservation r2 = new Reservation(ddia, james, LocalDateTime.now().minusDays(2), null, ReservationStatus.WAITING);
        Reservation r3 = new Reservation(capital, claire, LocalDateTime.now().minusDays(3), null, ReservationStatus.WAITING);
        Reservation r4 = new Reservation(invisibleCities, claire, LocalDateTime.now().minusDays(1), null, ReservationStatus.WAITING);

        reservationRepository.saveAll(List.of(r1, r2, r3, r4));

        log.info("Seeded {} members, {} books, {} loans, and {} reservations.",
                memberRepository.count(), bookRepository.count(), loanRepository.count(), reservationRepository.count());
    }
}
