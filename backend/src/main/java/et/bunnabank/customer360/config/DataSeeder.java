package et.bunnabank.customer360.config;

import et.bunnabank.customer360.domain.Account;
import et.bunnabank.customer360.domain.AccountStatus;
import et.bunnabank.customer360.domain.AlertRecord;
import et.bunnabank.customer360.domain.AlertRule;
import et.bunnabank.customer360.domain.AlertSeverity;
import et.bunnabank.customer360.domain.AlertStatus;
import et.bunnabank.customer360.domain.AppUser;
import et.bunnabank.customer360.domain.AuditLog;
import et.bunnabank.customer360.domain.Branch;
import et.bunnabank.customer360.domain.ChannelEventType;
import et.bunnabank.customer360.domain.ChannelType;
import et.bunnabank.customer360.domain.Customer;
import et.bunnabank.customer360.domain.Role;
import et.bunnabank.customer360.domain.SmsCategory;
import et.bunnabank.customer360.domain.SmsEvent;
import et.bunnabank.customer360.domain.SmsEventType;
import et.bunnabank.customer360.domain.SmsMessage;
import et.bunnabank.customer360.domain.SmsOptOut;
import et.bunnabank.customer360.domain.SmsPriority;
import et.bunnabank.customer360.domain.SmsStatus;
import et.bunnabank.customer360.domain.SmsTemplate;
import et.bunnabank.customer360.domain.Transaction;
import et.bunnabank.customer360.domain.TxnType;
import et.bunnabank.customer360.domain.UnlockRequest;
import et.bunnabank.customer360.domain.UnlockRequestType;
import et.bunnabank.customer360.domain.UnlockStatus;
import et.bunnabank.customer360.dto.ChannelIngestRequest;
import et.bunnabank.customer360.dto.ChannelIngestResponse;
import et.bunnabank.customer360.repository.AccountRepository;
import et.bunnabank.customer360.repository.AlertRecordRepository;
import et.bunnabank.customer360.repository.AlertRuleRepository;
import et.bunnabank.customer360.repository.AppUserRepository;
import et.bunnabank.customer360.repository.AuditLogRepository;
import et.bunnabank.customer360.repository.BranchRepository;
import et.bunnabank.customer360.repository.CustomerRepository;
import et.bunnabank.customer360.repository.SmsEventRepository;
import et.bunnabank.customer360.repository.SmsMessageRepository;
import et.bunnabank.customer360.repository.SmsOptOutRepository;
import et.bunnabank.customer360.repository.SmsTemplateRepository;
import et.bunnabank.customer360.repository.TransactionRepository;
import et.bunnabank.customer360.repository.UnlockRequestRepository;
import et.bunnabank.customer360.service.ChannelAlertService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = true)
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final AppUserRepository userRepository;
    private final BranchRepository branchRepository;
    private final CustomerRepository customerRepository;
    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final UnlockRequestRepository unlockRequestRepository;
    private final SmsTemplateRepository smsTemplateRepository;
    private final SmsMessageRepository smsMessageRepository;
    private final SmsEventRepository smsEventRepository;
    private final SmsOptOutRepository smsOptOutRepository;
    private final AlertRuleRepository alertRuleRepository;
    private final AlertRecordRepository alertRecordRepository;
    private final ChannelAlertService channelAlertService;
    private final AuditLogRepository auditLogRepository;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(
            AppUserRepository userRepository,
            BranchRepository branchRepository,
            CustomerRepository customerRepository,
            AccountRepository accountRepository,
            TransactionRepository transactionRepository,
            UnlockRequestRepository unlockRequestRepository,
            SmsTemplateRepository smsTemplateRepository,
            SmsMessageRepository smsMessageRepository,
            SmsEventRepository smsEventRepository,
            SmsOptOutRepository smsOptOutRepository,
            AlertRuleRepository alertRuleRepository,
            AlertRecordRepository alertRecordRepository,
            ChannelAlertService channelAlertService,
            AuditLogRepository auditLogRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.branchRepository = branchRepository;
        this.customerRepository = customerRepository;
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
        this.unlockRequestRepository = unlockRequestRepository;
        this.smsTemplateRepository = smsTemplateRepository;
        this.smsMessageRepository = smsMessageRepository;
        this.smsEventRepository = smsEventRepository;
        this.smsOptOutRepository = smsOptOutRepository;
        this.alertRuleRepository = alertRuleRepository;
        this.alertRecordRepository = alertRecordRepository;
        this.channelAlertService = channelAlertService;
        this.auditLogRepository = auditLogRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        seedUsers();
        seedBranches();
        seedCustomers();
        seedPortfolio();
        seedSmsTemplates();
        seedUnlockRequests();
        seedSmsMessages();
        seedSmsOptOuts();
        seedAlertRules();
        seedChannelEvents();
        seedAuditLogs();
        log.info("Demo data ready: {} users, {} branches, {} customers, {} accounts",
                userRepository.count(), branchRepository.count(), customerRepository.count(), accountRepository.count());
        log.info("SMS seed: {} messages, {} alert rules, {} channel alerts",
                smsMessageRepository.count(), alertRuleRepository.count(), alertRecordRepository.count());
        log.info("Demo login available for SUPER_ADMIN, BRANCH_MANAGER, OFFICER, TELLER, COMPLIANCE and IT_ADMIN");
    }

    private void seedUsers() {
        if (userRepository.count() > 0) return;

        // Head-office roles stay bank-wide.
        seedUser("admin", "Admin@123", "Abebe Kebede", Role.SUPER_ADMIN, "admin@bunnabank.et", "0911000001", null, true);
        seedUser("compliance", "Compliance@123", "Hanna Girma", Role.COMPLIANCE, "compliance@bunnabank.et", "0911000005", null, true);
        seedUser("itadmin", "Itadmin@123", "Yonas Mekonnen", Role.IT_ADMIN, "itadmin@bunnabank.et", "0911000006", null, true);

        // Branch roles are bound to Main branch (SOL 101) for the demo.
        seedUser("manager", "Manager@123", "Selam Tesfaye", Role.BRANCH_MANAGER, "manager@bunnabank.et", "0911000002", "101", true);
        seedUser("officer", "Officer@123", "Daniel Bekele", Role.OFFICER, "officer@bunnabank.et", "0911000003", "101", true);
        seedUser("teller", "Teller@123", "Meron Haile", Role.TELLER, "teller@bunnabank.et", "0911000004", "101", true);
        seedUser("demo", "demo", "Demo User", Role.OFFICER, "demo@bunnabank.et", "0911000007", "101", true);

        seedUser("demo.supervisor", "Demo@123", "Demo Supervisor", Role.SUPER_ADMIN, "demo.supervisor@bunnabank.et", "0911000101", null, true);
        seedUser("demo.manager", "Demo@123", "Demo Branch Manager", Role.BRANCH_MANAGER, "demo.manager@bunnabank.et", "0911000102", "101", true);
        seedUser("demo.officer", "Demo@123", "Demo Officer", Role.OFFICER, "demo.officer@bunnabank.et", "0911000103", "101", true);
        seedUser("demo.teller", "Demo@123", "Demo Teller", Role.TELLER, "demo.teller@bunnabank.et", "0911000104", "101", true);
        seedUser("demo.compliance", "Demo@123", "Demo Compliance", Role.COMPLIANCE, "demo.compliance@bunnabank.et", "0911000105", null, true);
        seedUser("demo.it", "Demo@123", "Demo IT Administrator", Role.IT_ADMIN, "demo.it@bunnabank.et", "0911000106", null, true);

        // Additional Main branch staff, including locked CBS users for the unlock demo.
        seedUser("cbs101.officer", "Demo@123", "Getachew Desta", Role.OFFICER, "getachew.desta@bunnabank.et", "0911000201", "101", false);
        seedUser("cbs101.teller", "Demo@123", "Hirut Alemu", Role.TELLER, "hirut.alemu@bunnabank.et", "0911000202", "101", false);
        seedUser("cbs101.service", "Demo@123", "Rahel Tesfaye", Role.OFFICER, "rahel.tesfaye@bunnabank.et", "0911000203", "101", true);
        seedUser("cbs101.support", "Demo@123", "Nahom Girma", Role.TELLER, "nahom.girma@bunnabank.et", "0911000204", "101", true);

        // Another branch, to prove that Main branch users cannot unlock them.
        seedUser("cbs102.manager", "Demo@123", "Bersabeh Kassa", Role.BRANCH_MANAGER, "bersabeh.kassa@bunnabank.et", "0911000301", "102", true);
        seedUser("cbs102.officer", "Demo@123", "Samuel Tadesse", Role.OFFICER, "samuel.tadesse@bunnabank.et", "0911000302", "102", false);
        seedUser("cbs102.teller", "Demo@123", "Liya Bekele", Role.TELLER, "liya.bekele@bunnabank.et", "0911000303", "102", false);
    }

    private void seedUser(String username, String rawPassword, String fullName, Role role,
                          String email, String phone, String branchCode, boolean active) {
        AppUser user = new AppUser();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(rawPassword));
        user.setFullName(fullName);
        user.setRole(role);
        user.setBranchCode(branchCode);
        user.setDistrict(branchCode == null ? "Head Office" : "Main");
        user.setEmail(email);
        user.setPhone(phone);
        user.setActive(active);
        user.setCreatedAt(LocalDateTime.now().minusMonths(6));
        userRepository.save(user);
    }

    private void seedBranches() {
        if (branchRepository.count() > 0) return;

        branch(101, "MAIN", "Main", "ዐብይ", "011-158-08-84", "Ato Zena Asefa", "Main", "Addis Ababa", "Bole Sub-City, Addis Ababa");
        branch(102, "HAYAHULET MAZORIA", "Hayahulet Mazoria", "ሃያ ሁለት ማዞሪያ", "011-6-62-21-33", "Ato Zebene Abera", "East A.A District", "Addis Ababa", "Hayahulet Mazoria, Addis Ababa");
        branch(103, "MESALEMIA", "Mesalemia", "መሳለሚያ", "011-278-22-46", "Ashagrachew Ale", "West A.A District", "Addis Ababa", "Merkato, Addis Ababa");
        branch(104, "BOLEMEDHANIALEM", "Bole Medhanialem", "ቦሌ መድኃኔዓለም", "011-662-2447", "Ato Ashenafi Tadesse", "East A.A District", "Addis Ababa", "Bole Medhanialem, Addis Ababa");
        branch(105, "ADAMA", "Adama", "አዳማ", "022-112-05-35", "Binyam G/mesekel", "Adama Area Office", "Oromia", "Adama");
        branch(106, "GENET", "Genet", "ገነት", "011-552-54-69", "Ato Adinew Hageru", "South A.A District", "Addis Ababa", "Genet, Addis Ababa");
        branch(107, "BAHIR DAR", "Bahir Dar", "ባህር ዳር", "058-222-22-00", "Mengistu Wolelaw", "Bahir Dar District", "Amhara", "Bahir Dar");
        branch(108, "AYER TENA", "Ayer Tena", "አየር ጤና", "011-348-65-00", "Melaku Tamene", "South A.A District", "Addis Ababa", "Ayer Tena, Addis Ababa");
        branch(109, "HABTE GIORGIS", "Habte Giorgis", "ሀብተጊዮርጊስ", "011-155-82-24", "Ato Semere Tirfu", "West A.A District", "Addis Ababa", "Habte Giorgis, Addis Ababa");
        branch(110, "ASIRA SIMINT MAZORIA", "Asira Simint Mazoria", "አስራስምንት ማዞሪያ", "011-280-07-97", "Ato Ephrem Meka", "West A.A District", "Addis Ababa", "Asira Simint Mazoria, Addis Ababa");
        branch(111, "BEKLO BET", "Beklo Bet", "በቅሎ ቤት", "011-416-32-30", "Ashenafi Lakew", "South A.A District", "Addis Ababa", "Beklo Bet, Addis Ababa");
        branch(112, "MEKELE", "Mekele", "መቀሌ", "034-440-00-94", "Ato Aklilu G/Medhin", "Mekele District", "Tigray", "Mekele");
        branch(113, "MERKATO", "Merkato", "መርካቶ", "011-278-14-35", "Ato Addisu Abisa", "West A.A District", "Addis Ababa", "Merkato, Addis Ababa");
        branch(114, "GONDER", "Gonder", "ጐንደር", "058-111-24-43", "Ato Eyasu", "Bahir Dar District", "Amhara", "Gonder");
        branch(115, "HOSSANA", "Hossana", "ሆሳእና", "046-555-21-61", "Binyam Amado", "Hawassa Area Office", "Centeral Ethiopia", "Hossana");
        branch(116, "BICHENA", "Bichena", "ብቸና", "058-665-10-53", "Ato Temesgen", "Debre Markos Area Office", "Amhara", "Bichena");
        branch(117, "KOBO", "Kobo", "ቆቦ", "033-334-12-74", "Ato Yohannes Molla", "Dessie District", "Amhara", "Kobo");
        branch(118, "JIMMA", "Jimma", "ጅማ", "047-112-20-85", "Desta W/senbet", "Jimma Area Office", "Oromia", "Jimma");
        branch(119, "HAWASSA", "Hawassa", "ሀዋሳ", "046-220-55-85", "Alem Muluneh", "Hawassa Area Office", "Sidama", "Hawassa");
        branch(120, "KOTEBE", "Kotebe", "ኮተቤ", "011-667-80-36", "Ato Yetemgeta Aregahgn", "East A.A District", "Addis Ababa", "Kotebe, Addis Ababa");
    }

    private void branch(int solId, String code, String name, String amharic, String phone,
                        String manager, String district, String region, String location) {
        Branch branch = new Branch();
        branch.setSolId(solId);
        branch.setCode(code);
        branch.setName(name);
        branch.setAmharicName(amharic);
        branch.setPhone(phone);
        branch.setManager(manager);
        branch.setManagerPhone("09" + (10000000 + solId));
        branch.setAltPhone(phone);
        branch.setCsm("Customer Service Manager");
        branch.setCsmPhone("09" + (20000000 + solId));
        branch.setDistrict(district);
        branch.setRegion(region);
        branch.setLocation(location);
        branchRepository.save(branch);
    }

    private void seedCustomers() {
        if (customerRepository.count() > 0) return;

        LocalDate today = LocalDate.now();

        Customer tibebu = customer("RC4410155", "TIBEBU TEFERI FENTIE", "TTF", "0911234567",
                "tibebu.teferi@email.com", "ET-1234567", "Bole Sub-City, Addis Ababa", "AMH", "SINGL",
                LocalDate.of(1985, 3, 15));
        Account tibebuSavings = account(tibebu, "1019501030289", "AB8711592", "SBA", "SL01", "101",
                AccountStatus.ACTIVE, LocalDate.of(2025, 12, 1), today.minusDays(1),
                1368.25, 0, 0, 50000, 66881.51, 65513.26);
        account(tibebu, "1019501030290", "AB8711593", "CAA", "CL01", "101",
                AccountStatus.ACTIVE, LocalDate.of(2023, 5, 10), today.minusDays(3),
                24500.00, 0, 0, 0, 120000, 95500);

        Customer tigist = customer("RC5521234", "TIGIST BEKELE WORKU", "TBW", "0922345678",
                "tigist.bekele@email.com", "ET-2345678", "Kirkos Sub-City, Addis Ababa", "AMH", "SINGL",
                LocalDate.of(1990, 7, 22));
        Account tigistCurrent = account(tigist, "1000345678", "AB8822341", "CAA", "CL01", "102",
                AccountStatus.ACTIVE, LocalDate.of(2019, 1, 20), today.minusDays(1),
                340200.00, 0, 0, 500000, 1590200, 1250000);

        Customer dawit = customer("RC6632345", "DAWIT HAILE GEBRE", "DHG", "0933456789",
                "dawit.haile@email.com", "ET-3456789", "Yeka Sub-City, Addis Ababa", "AMH", "SINGL",
                LocalDate.of(1978, 11, 5));
        Account dawitFrozen = account(dawit, "1000456789", "AB9933452", "SBA", "SL01", "103",
                AccountStatus.FROZEN, LocalDate.of(2015, 9, 14), today.minusDays(120),
                8900.50, 0, 8900.50, 0, 53900.50, 45000);

        Customer meron = customer("RC7743456", "MERON TADESSE ALEMU", "MTA", "0944567890",
                "meron.tadesse@email.com", "ET-4567890", "Lideta Sub-City, Addis Ababa", "AMH", "SINGL",
                LocalDate.of(1995, 2, 28));
        Account meronDeposit = account(meron, "1000567890", "AB7744563", "TDA", "TD01", "101",
                AccountStatus.ACTIVE, LocalDate.of(2021, 3, 1), today.minusDays(30),
                500000.00, 0, 500000.00, 500000, 500000, 0);

        Customer solomon = customer("RC8854567", "SOLOMON TESFAYE BEKELE", "STB", "0955678901",
                "solomon.tesfaye@email.com", "ET-5678901", "Nifas Silk Sub-City, Addis Ababa", "AMH", "SINGL",
                LocalDate.of(1982, 8, 19));
        account(solomon, "1000678901", "AB6655674", "SBA", "SL01", "104",
                AccountStatus.DORMANT, LocalDate.of(2012, 4, 30), today.minusDays(900),
                0, 0, 0, 0, 120000, 120000);

        Customer abebe = customer("RC9965678", "ABEBE BIKILA DEMISSIE", "ABD", "0912345678",
                "abebe.bikila@email.com", "ET-6789012", "Akaki Kality, Addis Ababa", "ORM", "SINGL",
                LocalDate.of(1988, 6, 12));
        account(abebe, "1000789012", "AB5546785", "SBA", "SL01", "105",
                AccountStatus.ACTIVE, LocalDate.of(2020, 2, 18), today.minusDays(2),
                76500.00, 1200, 0, 100000, 450000, 373500);

        Customer hana = customer("RC1076789", "HANA GIRMA WOLDE", "HGW", "0923456789",
                "hana.girma@email.com", "ET-7890123", "Gulele Sub-City, Addis Ababa", "AMH", "SINGL",
                LocalDate.of(1993, 4, 9));
        account(hana, "1000890123", "AB4437896", "SBA", "SL01", "106",
                AccountStatus.ACTIVE, LocalDate.of(2022, 8, 5), today.minusDays(4),
                12400.75, 0, 0, 25000, 98000, 85599.25);

        Customer yonas = customer("RC2187890", "YONAS MEKONNEN TADESSE", "YMT", "0934567890",
                "yonas.mekonnen@email.com", "ET-8901234", "Kolfe Keranio, Addis Ababa", "AMH", "SINGL",
                LocalDate.of(1987, 10, 30));
        Account yonasFrozen = account(yonas, "1000901234", "AB3328907", "CAA", "CL01", "107",
                AccountStatus.FROZEN, LocalDate.of(2018, 7, 11), today.minusDays(60),
                156000.00, 0, 0, 200000, 640000, 484000);

        Customer sara = customer("RC3298901", "SARA AHMED MOHAMMED", "SAM", "0945678901",
                "sara.ahmed@email.com", "ET-9012345", "Bole Sub-City, Addis Ababa", "AMH", "JNTLY",
                LocalDate.of(1991, 12, 3));
        account(sara, "1001012345", "AB2219018", "SBA", "SL01", "102",
                AccountStatus.ACTIVE, LocalDate.of(2021, 11, 22), today.minusDays(1),
                43250.00, 0, 0, 75000, 210000, 166750);

        Customer getachew = customer("RC4309012", "GETACHEW ALEMAYEHU BEKELE", "GAB", "0956789012",
                "getachew.alemayehu@email.com", "ET-0123456", "Merkato, Addis Ababa", "AMH", "CORP",
                LocalDate.of(1975, 1, 25));
        account(getachew, "1001123456", "AB1100129", "CAA", "CL01", "113",
                AccountStatus.ACTIVE, LocalDate.of(2017, 3, 28), today.minusDays(1),
                880000.00, 0, 0, 1000000, 5200000, 4320000);

        seedTransactions(tibebuSavings, tigistCurrent, dawitFrozen, meronDeposit);
    }

    /**
     * Adds a broader demo portfolio so district/branch reports and searches have
     * realistic depth across every branch, not just the hand-written showcase set.
     */
    private void seedPortfolio() {
        if (customerRepository.count() > 10) return;
        List<Branch> branches = branchRepository.findAllByOrderByRegionAscNameAsc();
        if (branches.isEmpty()) return;

        String[] firstNames = {
                "ABEL", "BETELHEM", "CHALA", "DENBEL", "EDEN", "FIKRU", "GENET", "HAWI",
                "IBRAHIM", "JEMAL", "KALKIDAN", "LEMLEM", "MULU", "NAHOM", "OBSSA", "PNINA",
                "RAHEL", "SAMUEL", "TIGIST", "WORKU"
        };
        String[] lastNames = {
                "ABERA", "BEKELE", "CHERU", "DESTA", "EYASSU", "GEBRE", "HAILE", "ISMAIL",
                "JOTE", "KEBEDE", "LEMMA", "MULATU", "NEGASH", "OLANI", "PETROS", "REDAE",
                "SHIFERAW", "TADESSE", "ULUMA", "WOLDE"
        };
        AccountStatus[] statuses = {
                AccountStatus.ACTIVE, AccountStatus.ACTIVE, AccountStatus.ACTIVE, AccountStatus.FROZEN,
                AccountStatus.ACTIVE, AccountStatus.DORMANT, AccountStatus.ACTIVE, AccountStatus.CLOSED
        };

        LocalDate today = LocalDate.now();
        int seq = 1;

        for (int branchIndex = 0; branchIndex < branches.size(); branchIndex++) {
            Branch branch = branches.get(branchIndex);
            int customersForBranch = 2 + (branchIndex % 2); // 2 or 3 per branch

            for (int i = 0; i < customersForBranch; i++) {
                int nameIndex = (branchIndex * 3 + i) % firstNames.length;
                String firstName = firstNames[nameIndex];
                String lastName = lastNames[(branchIndex * 5 + i) % lastNames.length];

                String customerNo = String.format("RC9%06d", seq);
                String phone = String.format("0921%06d", seq);
                String accountNo = String.format("2019%06d", seq);
                AccountStatus status = statuses[(branchIndex + i) % statuses.length];

                Customer customer = customer(
                        customerNo,
                        firstName + " " + lastName + " DEMO",
                        firstName.substring(0, 1) + lastName.substring(0, 1) + "D",
                        phone,
                        firstName.toLowerCase() + "." + lastName.toLowerCase() + seq + "@email.com",
                        String.format("ET-9%06d", seq),
                        branch.getLocation() == null ? branch.getName() : branch.getLocation(),
                        "AMH",
                        i == 0 ? "SINGL" : "JNTLY",
                        LocalDate.of(1970 + (seq % 35), 1 + (seq % 12), 1 + (seq % 27))
                );

                double clear = 1200 + (seq * 1379L % 480000);
                double lien = status == AccountStatus.FROZEN ? clear : (seq % 5 == 0 ? clear * 0.15 : 0);
                double limit = status == AccountStatus.ACTIVE ? 25000 + (seq * 7919L % 900000) : 0;

                account(
                        customer,
                        accountNo,
                        String.format("AB%07d", 9000000 + seq),
                        status == AccountStatus.FROZEN ? "CAA" : "SBA",
                        status == AccountStatus.FROZEN ? "CL01" : "SL01",
                        String.valueOf(branch.getSolId()),
                        status,
                        today.minusDays(200L + seq * 37L % 2200L),
                        today.minusDays(seq % 180),
                        clear,
                        seq % 9 == 0 ? 500 : 0,
                        lien,
                        limit,
                        clear * 2.4,
                        clear * 1.3
                );

                // A meaningful share of customers hold a second account.
                if (seq % 3 == 0) {
                    account(
                            customer,
                            String.format("2020%06d", seq),
                            String.format("AB%07d", 9200000 + seq),
                            "CAA",
                            "CL01",
                            String.valueOf(branch.getSolId()),
                            AccountStatus.ACTIVE,
                            today.minusDays(400L + seq * 23L % 1200L),
                            today.minusDays(seq % 30),
                            35000 + (seq * 4211L % 260000),
                            0,
                            0,
                            150000,
                            900000,
                            700000
                    );
                }

                seq++;
            }
        }
    }

    private Customer customer(String customerNo, String fullName, String shortName, String phone, String email,
                              String nationalId, String address, String language, String constitution, LocalDate dob) {
        Customer customer = new Customer();
        customer.setCustomerNo(customerNo);
        customer.setFullName(fullName);
        customer.setShortName(shortName);
        customer.setPhoneNo(phone);
        customer.setEmail(email);
        customer.setNationalId(nationalId);
        customer.setAddress(address);
        customer.setLanguage(language);
        customer.setConstitution(constitution);
        customer.setDateOfBirth(dob);
        customer.setCreatedAt(LocalDateTime.now().minusYears(3));
        return customerRepository.save(customer);
    }

    private Account account(Customer customer, String accountNo, String internalId, String schemeType, String schemeCode,
                            String branchCode, AccountStatus status, LocalDate openDate, LocalDate lastTxnDate,
                            double clear, double unclear, double lien, double limit, double deposits, double withdrawals) {
        Account account = new Account();
        account.setCustomer(customer);
        account.setAccountNo(accountNo);
        account.setInternalAccountId(internalId);
        account.setAccountType(schemeType);
        account.setSchemeType(schemeType);
        account.setSchemeCode(schemeCode);
        account.setCurrency("ETB");
        account.setBranchCode(branchCode);
        account.setAccountStatus(status);
        account.setOpenDate(openDate);
        account.setLastTransactionDate(lastTxnDate);
        account.setClearBalance(BigDecimal.valueOf(clear));
        account.setUnclearBalance(BigDecimal.valueOf(unclear));
        account.setLienAmount(BigDecimal.valueOf(lien));
        account.setSanctionedLimit(BigDecimal.valueOf(limit));
        account.setTotalDepositAmount(BigDecimal.valueOf(deposits));
        account.setTotalWithdrawalAmount(BigDecimal.valueOf(withdrawals));
        return accountRepository.save(account);
    }

    private void seedTransactions(Account tibebu, Account tigist, Account dawit, Account meron) {
        txn(tibebu, 1, TxnType.CREDIT, 15000, "Salary Deposit", "BRANCH", "SUCCESS");
        txn(tibebu, 2, TxnType.DEBIT, 2500, "ATM Withdrawal", "ATM", "SUCCESS");
        txn(tibebu, 3, TxnType.DEBIT, 800, "Utility Bill Payment", "MOBILE", "SUCCESS");
        txn(tibebu, 5, TxnType.CREDIT, 5000, "Transfer Received", "ONLINE", "SUCCESS");
        txn(tibebu, 7, TxnType.DEBIT, 1200, "POS Purchase", "POS", "SUCCESS");
        txn(tibebu, 10, TxnType.DEBIT, 300, "Mobile Recharge", "MOBILE", "SUCCESS");
        txn(tibebu, 15, TxnType.CREDIT, 20000, "Business Income", "BRANCH", "SUCCESS");
        txn(tibebu, 20, TxnType.DEBIT, 500, "Failed Transfer", "ONLINE", "FAILED");

        txn(tigist, 1, TxnType.CREDIT, 50000, "Business Revenue", "BRANCH", "SUCCESS");
        txn(tigist, 3, TxnType.DEBIT, 12000, "Supplier Payment", "ONLINE", "SUCCESS");
        txn(tigist, 6, TxnType.DEBIT, 3500, "ATM Withdrawal", "ATM", "SUCCESS");
        txn(tigist, 9, TxnType.CREDIT, 8000, "Refund", "ONLINE", "SUCCESS");
        txn(tigist, 12, TxnType.DEBIT, 1500, "POS Purchase", "POS", "SUCCESS");

        txn(dawit, 60, TxnType.DEBIT, 1200, "POS Purchase", "POS", "SUCCESS");
        txn(dawit, 90, TxnType.CREDIT, 5000, "Deposit", "BRANCH", "SUCCESS");

        txn(meron, 30, TxnType.CREDIT, 500000, "Fixed Deposit Opening", "BRANCH", "SUCCESS");
        txn(meron, 120, TxnType.CREDIT, 15000, "Interest Credit", "SYSTEM", "SUCCESS");

        // Failed transactions that the TransactionFailureMonitor converts into
        // channel alerts shortly after startup (same path as a real switch feed).
        txn(tibebu, 0, TxnType.DEBIT, 2500, "ATM cash withdrawal", "ATM", "FAILED",
                "ATM_CASH_JAM", "Cash dispenser jammed before notes were dispensed", "TXN-SEED-ATM-101");
        txn(tigist, 1, TxnType.DEBIT, 12000, "Mobile transfer", "MOBILE", "FAILED",
                "MOBILE_TIMEOUT", "Mobile banking request timed out", "TXN-SEED-MOB-102");
        txn(dawit, 2, TxnType.DEBIT, 35000, "Internet banking transfer", "ONLINE", "FAILED",
                "INSUFFICIENT_FUNDS", "Account balance below requested amount", "TXN-SEED-ONL-103");
        txn(meron, 0, TxnType.DEBIT, 800, "POS purchase", "POS", "FAILED",
                "POS_LIMIT", "Daily POS limit exceeded", "TXN-SEED-POS-101");
        txn(tibebu, 3, TxnType.DEBIT, 500, "USSD balance transfer", "USSD", "FAILED",
                "USSD_SESSION_DROPPED", "USSD session dropped before confirmation", "TXN-SEED-USSD-101");
        txn(tigist, 4, TxnType.DEBIT, 1500, "Card e-commerce payment", "CARD", "FAILED",
                "CARD_3DS_FAILED", "3-D Secure authentication failed", "TXN-SEED-CARD-102");
    }

    private void txn(Account account, int daysAgo, TxnType type, double amount, String description,
                     String channel, String status) {
        txn(account, daysAgo, type, amount, description, channel, status, null, null, null);
    }

    private void txn(Account account, int daysAgo, TxnType type, double amount, String description,
                     String channel, String status, String errorCode, String errorMessage, String externalRef) {
        Transaction transaction = new Transaction();
        transaction.setAccount(account);
        transaction.setTxnDate(LocalDateTime.now().minusDays(daysAgo));
        transaction.setTxnType(type);
        transaction.setAmount(BigDecimal.valueOf(amount));
        transaction.setDescription(description);
        transaction.setChannel(channel);
        transaction.setStatus(status);
        transaction.setErrorCode(errorCode);
        transaction.setErrorMessage(errorMessage);
        transaction.setExternalRef(externalRef);
        transactionRepository.save(transaction);
    }

    private void seedSmsTemplates() {
        if (smsTemplateRepository.count() > 0) return;

        smsTemplate("TXN_DEBIT", "Debit transaction alert",
                "Dear {name}, ETB {amount} was debited from account {account}. Available balance ETB {balance}.",
                "ውድ {name}፣ ከመለያ {account} ብር {amount} ተወግዷል። ቀሪ ሂሳብ ብር {balance}።",
                SmsCategory.TRANSACTION);
        smsTemplate("TXN_CREDIT", "Credit transaction alert",
                "Dear {name}, ETB {amount} was credited to account {account}. Available balance ETB {balance}.",
                "ውድ {name}፣ ወደ መለያ {account} ብር {amount} ገቢ ሆኗል። ቀሪ ሂሳብ ብር {balance}።",
                SmsCategory.TRANSACTION);
        smsTemplate("OTP", "One-time password",
                "Your Bunna Bank verification code is {otp}. It expires in 10 minutes. Never share this code.",
                "የቡና ባንክ ማረጋገጫ ኮድዎ {otp} ነው። በ10 ደቂቃ ውስጥ ያበቃል። ይህን ኮድ ለማንም አያጋሩ።",
                SmsCategory.OTP);
        smsTemplate("ACCOUNT_UNLOCK", "Account unlock notice",
                "Your account {account} has been unlocked. If this was not you, call Bunna Bank immediately.",
                "መለያዎ {account} ተከፍቷል። ይህ እርስዎ ካልሆኑ ወዲያውኑ ቡና ባንክን ይደውሉ።",
                SmsCategory.SERVICE);
        smsTemplate("BRANCH_NOTICE", "Branch notice",
                "Bunna Bank: {message}",
                "ቡና ባንክ: {message}",
                SmsCategory.MARKETING);
        smsTemplate("TXN_FAILED_CUSTOMER", "Failed transaction customer notice",
                "Dear {name}, your {event} on {channel} for account {account} could not be completed. "
                        + "Amount ETB {amount}. Ref {reference}. {error} Call 8390 for help.",
                null,
                SmsCategory.TRANSACTION);
        smsTemplate("TXN_FAILED_OPS", "Failed transaction operations alert",
                "Bunna Bank ALERT {severity}: {event} on {channel}. {name} ({account}) ETB {amount}. "
                        + "Error {errorCode}. Ref {reference}. Branch {branch}.",
                null,
                SmsCategory.ALERT);
        smsTemplate("FRAUD_ALERT_CUSTOMER", "Suspicious transaction customer notice",
                "Dear {name}, a suspicious {event} on {channel} was blocked for account {account}. "
                        + "Ref {reference}. Call 8390 immediately if this was not you.",
                null,
                SmsCategory.ALERT);
        smsTemplate("TXN_REVERSAL", "Transaction reversal notice",
                "Dear {name}, ETB {amount} was reversed on account {account}. Ref {reference}.",
                null,
                SmsCategory.TRANSACTION);
        smsTemplate("CHANNEL_OUTAGE_OPS", "Channel outage operations notice",
                "Bunna Bank OPS: {channel} channel issue detected at {time}. {event}. "
                        + "Error {errorCode}. Please check the switch.",
                null,
                SmsCategory.ALERT);
    }

    private void smsTemplate(String code, String name, String bodyEn, String bodyAm, SmsCategory category) {
        SmsTemplate template = new SmsTemplate();
        template.setCode(code);
        template.setName(name);
        template.setBodyEn(bodyEn);
        template.setBodyAm(bodyAm);
        template.setCategory(category);
        template.setActive(true);
        smsTemplateRepository.save(template);
    }

    private void seedUnlockRequests() {
        if (unlockRequestRepository.count() > 0) return;

        unlock("DAWIT HAILE GEBRE", "1000456789", UnlockRequestType.UNLOCK,
                "Customer requested unlock at branch after identity verification.",
                UnlockStatus.PENDING_APPROVAL, "demo.officer", "demo.officer", null,
                "UNL-100001", LocalDateTime.now().minusHours(2), null);

        unlock("MERON TADESSE ALEMU", "1000567890", UnlockRequestType.RESET,
                "Customer forgot internet banking password and requested a reset.",
                UnlockStatus.PENDING_VERIFICATION, "demo.teller", null, null,
                "UNL-100002", LocalDateTime.now().minusMinutes(20), null);

        unlock("SOLOMON TESFAYE BEKELE", "1000678901", UnlockRequestType.UNLOCK,
                "Dormant account reactivation after branch visit.",
                UnlockStatus.COMPLETED, "officer", "officer", "manager",
                "UNL-100003", LocalDateTime.now().minusDays(1), LocalDateTime.now().minusDays(1).plusMinutes(35));

        unlock("YONAS MEKONNEN TADESSE", "1000901234", UnlockRequestType.UNLOCK,
                "Request did not pass identity verification.",
                UnlockStatus.REJECTED, "teller", "teller", "compliance",
                "UNL-100004", LocalDateTime.now().minusDays(2), LocalDateTime.now().minusDays(2).plusMinutes(50));
    }

    private void unlock(String customerName, String accountNo, UnlockRequestType type, String reason,
                        UnlockStatus status, String requestedBy, String verifiedBy, String approvedBy,
                        String reference, LocalDateTime createdAt, LocalDateTime completedAt) {
        UnlockRequest request = new UnlockRequest();
        request.setCustomerName(customerName);
        request.setAccountNo(accountNo);
        request.setBranchCode(accountRepository.findByAccountNo(accountNo)
                .map(Account::getBranchCode)
                .orElse("101"));
        request.setRequestType(type);
        request.setReason(reason);
        request.setStatus(status);
        request.setRequestedBy(requestedBy);
        request.setVerifiedBy(verifiedBy);
        request.setApprovedBy(approvedBy);
        request.setReferenceCode(reference);
        request.setCreatedAt(createdAt);
        request.setExpiresAt(createdAt.plusMinutes(15));
        request.setCompletedAt(completedAt);
        if (status == UnlockStatus.REJECTED) {
            request.setDecisionNote("Identity documents could not be verified. Customer asked to visit the branch with a valid ID.");
        } else if (status == UnlockStatus.COMPLETED) {
            request.setDecisionNote("Verified and approved. Account reactivated.");
        }
        unlockRequestRepository.save(request);
    }

    private void seedSmsMessages() {
        if (smsMessageRepository.count() > 0) return;

        LocalDateTime now = LocalDateTime.now();
        sms("TXN_DEBIT", "0911234567", "Dear TTF, ETB 2,500.00 was debited from account ****0289. Available balance ETB 1,368.25.",
                SmsCategory.TRANSACTION, SmsStatus.DELIVERED, "demo.officer", 2);
        sms("TXN_CREDIT", "0922345678", "Dear TBW, ETB 50,000.00 was credited to account ****5678. Available balance ETB 340,200.00.",
                SmsCategory.TRANSACTION, SmsStatus.DELIVERED, "demo.officer", 2);
        sms("OTP", "0933456789", "Your Bunna Bank verification code is 481920. It expires in 10 minutes. Never share this code.",
                SmsCategory.OTP, SmsStatus.SENT, "demo.teller", 2);
        sms("BRANCH_NOTICE", "0944567890", "Bunna Bank: Meron branch will open at 8:30 AM tomorrow for month-end services.",
                SmsCategory.MARKETING, SmsStatus.SENT, "demo.manager", 2);
        sms(null, "0955678901", "Bunna Bank: your statement for November is ready on the mobile app.",
                SmsCategory.ALERT, SmsStatus.FAILED, "demo.officer", 1,
                "Handset unreachable", "HANDSET_UNREACHABLE", 3, null, null, SmsPriority.NORMAL);
        sms("BRANCH_NOTICE", "0911234567", "Bunna Bank: your monthly account statement will be sent tomorrow morning.",
                SmsCategory.MARKETING, SmsStatus.SCHEDULED, "demo.manager", 1,
                null, null, 0, now.plusHours(6), now.plusHours(6), SmsPriority.LOW);
        sms("TXN_DEBIT", "0922345678", "Dear TBW, ETB 12,000.00 debit alert is being retried for account ****5678.",
                SmsCategory.TRANSACTION, SmsStatus.RETRYING, "demo.officer", 2,
                "Provider timeout, retry pending", "PROVIDER_TIMEOUT", 1, null, now.plusMinutes(2), SmsPriority.HIGH);
        sms("BRANCH_NOTICE", "0955678901", "Bunna Bank: pre-approved loan offer for your account.",
                SmsCategory.MARKETING, SmsStatus.BLOCKED, "demo.manager", 1,
                "Recipient has opted out of alert SMS", "OPTED_OUT", 0, null, null, SmsPriority.LOW);
        sms(null, "0966778899", "Bunna Bank: your statement is ready on the mobile app.",
                SmsCategory.ALERT, SmsStatus.FAILED, "demo.officer", 1,
                "Handset unreachable after 3 attempts", "HANDSET_UNREACHABLE", 3, null, null, SmsPriority.NORMAL);
    }

    private void sms(String templateCode, String phone, String body, SmsCategory category,
                     SmsStatus status, String requestedBy, int segments) {
        sms(templateCode, phone, body, category, status, requestedBy, segments,
                status == SmsStatus.FAILED ? "Handset unreachable" : null,
                status == SmsStatus.FAILED ? "HANDSET_UNREACHABLE" : null,
                status == SmsStatus.QUEUED || status == SmsStatus.SCHEDULED ? 0 : 1,
                null, null, SmsPriority.NORMAL);
    }

    private void sms(String templateCode, String phone, String body, SmsCategory category,
                     SmsStatus status, String requestedBy, int segments, String error, String failureCode,
                     int attempts, LocalDateTime scheduledAt, LocalDateTime nextAttemptAt, SmsPriority priority) {
        LocalDateTime now = LocalDateTime.now();
        SmsMessage message = new SmsMessage();
        message.setTemplateCode(templateCode);
        message.setToPhone(phone);
        message.setBody(body);
        message.setCategory(category);
        message.setStatus(status);
        message.setProvider("DEMO");
        message.setProviderMessageId("DEMO-SEED-" + System.nanoTime());
        message.setSegments(segments);
        message.setCost(status == SmsStatus.BLOCKED ? BigDecimal.ZERO : BigDecimal.valueOf(0.35 * segments));
        message.setRequestedBy(requestedBy);
        customerRepository.findByPhoneNo(phone).ifPresent(customer -> {
            message.setCustomerNo(customer.getCustomerNo());
            List<String> branches = customer.getAccounts().stream()
                    .map(Account::getBranchCode)
                    .filter(branch -> branch != null && !branch.isBlank())
                    .distinct()
                    .toList();
            if (branches.size() == 1) message.setBranchCode(branches.get(0));
        });
        message.setPriority(priority == null ? SmsPriority.NORMAL : priority);
        message.setAttempts(status == SmsStatus.SCHEDULED || status == SmsStatus.QUEUED || status == SmsStatus.BLOCKED
                ? 0 : Math.max(1, attempts));
        message.setMaxAttempts(3);
        message.setFailureCode(failureCode);
        message.setError(error);
        message.setCreatedAt(now.minusHours(4));
        message.setScheduledAt(scheduledAt);
        message.setNextAttemptAt(nextAttemptAt);
        if (status != SmsStatus.SCHEDULED && status != SmsStatus.QUEUED && status != SmsStatus.BLOCKED) {
            message.setSentAt(now.minusHours(3));
            message.setLastAttemptAt(now.minusHours(3));
        }
        if (status == SmsStatus.DELIVERED) message.setDeliveredAt(now.minusHours(2));
        smsMessageRepository.save(message);

        smsEvent(message, SmsEventType.CREATED, "Seeded demo message", requestedBy, now.minusHours(4));
        if (status == SmsStatus.SCHEDULED) {
            smsEvent(message, SmsEventType.SCHEDULED, "Scheduled for " + scheduledAt, requestedBy, now.minusHours(4));
        } else {
            smsEvent(message, SmsEventType.QUEUED, "Queued for dispatch", requestedBy, now.minusHours(4));
        }
        if (status == SmsStatus.BLOCKED) {
            smsEvent(message, SmsEventType.BLOCKED, "Blocked because recipient opted out", requestedBy, now.minusHours(3));
        }
        if (status == SmsStatus.SENT || status == SmsStatus.DELIVERED || status == SmsStatus.FAILED
                || status == SmsStatus.RETRYING) {
            smsEvent(message, SmsEventType.DISPATCHED, "Handed to DEMO provider", "system", now.minusHours(3));
            smsEvent(message, SmsEventType.SENT, "Provider accepted the message", "system", now.minusHours(3));
        }
        if (status == SmsStatus.DELIVERED) {
            smsEvent(message, SmsEventType.DELIVERED, "Delivery receipt received", "system", now.minusHours(2));
        }
        if (status == SmsStatus.FAILED) {
            smsEvent(message, SmsEventType.FAILED, error == null ? "Provider failure" : error, "system", now.minusHours(2));
            smsEvent(message, SmsEventType.RETRY_EXHAUSTED, "Retry limit reached", "system", now.minusHours(2));
        }
        if (status == SmsStatus.RETRYING) {
            smsEvent(message, SmsEventType.RETRY_SCHEDULED,
                    "Retry scheduled for " + nextAttemptAt, "system", now.minusMinutes(10));
        }
    }

    private void smsEvent(SmsMessage message, SmsEventType type, String detail, String actor, LocalDateTime at) {
        SmsEvent event = new SmsEvent();
        event.setMessageId(message.getId());
        event.setEventType(type);
        event.setDetail(detail);
        event.setActor(actor);
        event.setProviderMessageId(message.getProviderMessageId());
        event.setOccurredAt(at);
        smsEventRepository.save(event);
    }

    private void seedSmsOptOuts() {
        if (smsOptOutRepository.count() > 0) return;

        SmsOptOut optOut = new SmsOptOut();
        optOut.setPhone("0955678901");
        optOut.setActive(true);
        optOut.setReason("Customer replied STOP");
        optOut.setSource("INBOUND_SMS");
        smsOptOutRepository.save(optOut);
    }

    private void seedAlertRules() {
        if (alertRuleRepository.count() > 0) return;

        alertRule("FRAUD_CRITICAL", "Suspected fraud / risk block",
                null, ChannelEventType.FRAUD_SUSPECTED, null, null, AlertSeverity.CRITICAL,
                true, true, null, "FRAUD_ALERT_CUSTOMER", "TXN_FAILED_OPS", 10, 30,
                "Immediate customer and operations notification for suspected fraud.");
        alertRule("SYSTEM_ERROR_OPS", "Channel system error",
                null, ChannelEventType.SYSTEM_ERROR, null, null, AlertSeverity.CRITICAL,
                false, true, null, null, "CHANNEL_OUTAGE_OPS", 15, 5,
                "Infrastructure failures notify operations only; customers are spared noise.");
        alertRule("SWIFT_HIGH_VALUE", "High value SWIFT failure",
                ChannelType.SWIFT, null, bd(100000), null, AlertSeverity.CRITICAL,
                true, true, null, "TXN_FAILED_CUSTOMER", "TXN_FAILED_OPS", 20, 30,
                "SWIFT failures above ETB 100,000 escalate to critical.");
        alertRule("HIGH_VALUE_FAILURE", "High value transaction failure",
                null, null, bd(25000), null, AlertSeverity.HIGH,
                true, true, null, "TXN_FAILED_CUSTOMER", "TXN_FAILED_OPS", 30, 15,
                "Any channel failure at or above ETB 25,000.");
        alertRule("MOBILE_TIMEOUT", "Mobile banking timeout",
                ChannelType.MOBILE, ChannelEventType.TXN_TIMEOUT, null, null, AlertSeverity.HIGH,
                true, true, null, "TXN_FAILED_CUSTOMER", "TXN_FAILED_OPS", 40, 10,
                "Mobile app timeouts are high severity and notify both sides.");
        alertRule("API_PROVIDER_ERROR", "API / partner provider error",
                ChannelType.API, ChannelEventType.PROVIDER_ERROR, null, null, AlertSeverity.HIGH,
                true, true, null, "TXN_FAILED_CUSTOMER", "TXN_FAILED_OPS", 45, 10,
                "Upstream API or partner failures affecting customer requests.");
        alertRule("ATM_FAILURE", "ATM transaction failure",
                ChannelType.ATM, null, null, null, AlertSeverity.MEDIUM,
                true, true, null, "TXN_FAILED_CUSTOMER", "TXN_FAILED_OPS", 50, 10,
                "ATM cash, host and dispenser failures.");
        alertRule("CARD_AUTH", "Card authentication failure",
                ChannelType.CARD, ChannelEventType.AUTH_FAILURE, null, null, AlertSeverity.MEDIUM,
                true, true, null, "TXN_FAILED_CUSTOMER", "TXN_FAILED_OPS", 60, 10,
                "3-D Secure and card authentication failures.");
        alertRule("DEFAULT_FAILURE", "Default failure handling",
                null, null, null, null, AlertSeverity.LOW,
                true, true, null, "TXN_FAILED_CUSTOMER", "TXN_FAILED_OPS", 900, 15,
                "Catch-all rule so no channel failure is silently dropped.");
    }

    private void alertRule(String code, String name, ChannelType channel, ChannelEventType eventType,
                           BigDecimal minAmount, BigDecimal maxAmount, AlertSeverity severity,
                           boolean notifyCustomer, boolean notifyOperations, String operationsPhone,
                           String customerTemplate, String operationsTemplate, int priority, int cooldownMinutes,
                           String description) {
        AlertRule rule = new AlertRule();
        rule.setCode(code);
        rule.setName(name);
        rule.setChannel(channel);
        rule.setEventType(eventType);
        rule.setMinAmount(minAmount);
        rule.setMaxAmount(maxAmount);
        rule.setSeverity(severity);
        rule.setNotifyCustomer(notifyCustomer);
        rule.setNotifyOperations(notifyOperations);
        rule.setOperationsPhone(operationsPhone);
        rule.setCustomerTemplateCode(customerTemplate);
        rule.setOperationsTemplateCode(operationsTemplate);
        rule.setPriority(priority);
        rule.setCooldownMinutes(cooldownMinutes);
        rule.setActive(true);
        rule.setDescription(description);
        alertRuleRepository.save(rule);
    }

    private void seedChannelEvents() {
        if (alertRecordRepository.count() > 0) return;

        LocalDateTime now = LocalDateTime.now();
        ChannelIngestResponse atm = ingest("ATM", "TXN_FAILED", "1019501030289", bd(2500),
                "ATM_CASH_JAM", "Cash dispenser jammed before notes were dispensed",
                "ATM_SWITCH", now.minusMinutes(45), "SEED-ATM-101");
        ingest("MOBILE", "TXN_TIMEOUT", "1000345678", bd(12000),
                "MOBILE_TIMEOUT", "Mobile banking request timed out",
                "MOBILE_GATEWAY", now.minusHours(2), "SEED-MOB-102");
        ingest("ONLINE", "TXN_FAILED", "1000456789", bd(35000),
                "INSUFFICIENT_FUNDS", "Account balance below requested amount",
                "INTERNET_BANKING", now.minusHours(3), "SEED-ONL-103");
        ChannelIngestResponse pos = ingest("POS", "TXN_DECLINED", "1000567890", bd(800),
                "POS_LIMIT", "Daily POS limit exceeded",
                "POS_SWITCH", now.minusHours(5), "SEED-POS-101");
        ChannelIngestResponse card = ingest("CARD", "AUTH_FAILURE", "1000678901", bd(1500),
                "CARD_3DS_FAILED", "3-D Secure authentication failed",
                "CARD_MANAGEMENT", now.minusDays(1), "SEED-CARD-104");
        ingest("API", "PROVIDER_ERROR", "1000789012", bd(75000),
                "API_GATEWAY_502", "Upstream provider unavailable",
                "API_GATEWAY", now.minusDays(1), "SEED-API-105");
        ingest("USSD", "NETWORK_ERROR", "1000890123", bd(500),
                "USSD_SESSION_DROPPED", "USSD session dropped before confirmation",
                "USSD_GATEWAY", now.minusDays(2), "SEED-USSD-106");
        ingest("SWIFT", "TXN_FAILED", "1001123456", bd(250000),
                "SWIFT_TIMEOUT", "SWIFT acknowledgement timeout",
                "SWIFT_INTERFACE", now.minusDays(2), "SEED-SWIFT-113");
        ingest("MOBILE", "FRAUD_SUSPECTED", "1000901234", bd(48000),
                "FRAUD_RISK_SCORE", "Risk score above threshold",
                "FRAUD_ENGINE", now.minusHours(6), "SEED-FRAUD-107");
        ingest("ATM", "SYSTEM_ERROR", "1001012345", null,
                "ATM_HOST_DOWN", "ATM host unreachable",
                "ATM_MONITOR", now.minusMinutes(30), "SEED-ATM-HOST-102");
        ChannelIngestResponse reversed = ingest("BRANCH", "TXN_REVERSED", "1019501030289", bd(5000),
                "BRANCH_REVERSAL", "Teller reversal posted",
                "CORE_BANKING", now.minusDays(4), "SEED-REV-101");
        ingest("AGENT", "TXN_FAILED", "1000789012", bd(3000),
                "AGENT_FLOAT_LOW", "Agent float insufficient",
                "AGENT_BANKING", now.minusHours(8), "SEED-AGENT-105");

        markAlert(atm.alertReference(), AlertStatus.ACKNOWLEDGED, "demo.manager", now.minusMinutes(35), null);
        markAlert(pos.alertReference(), AlertStatus.ACKNOWLEDGED, "demo.officer", now.minusHours(4),
                "Customer contacted; limit explained.");
        markAlert(card.alertReference(), AlertStatus.RESOLVED, "demo.compliance", now.minusHours(20),
                "Customer re-authenticated successfully. No fraud indicators.");
        markAlert(reversed.alertReference(), AlertStatus.RESOLVED, "demo.officer", now.minusDays(4).plusHours(1),
                "Reversal confirmed in core banking.");
    }

    private ChannelIngestResponse ingest(String channel, String eventType, String accountNo, BigDecimal amount,
                                         String errorCode, String errorMessage, String source,
                                         LocalDateTime occurredAt, String dedupeKey) {
        ChannelIngestRequest request = new ChannelIngestRequest(
                null, channel, eventType, accountNo, null, null, null,
                amount, "ETB", null, errorCode, errorMessage, source, null,
                occurredAt, dedupeKey, null, null
        );
        return channelAlertService.ingest(request, "demo.seed");
    }

    private void markAlert(String reference, AlertStatus status, String actor, LocalDateTime at, String note) {
        if (reference == null) return;
        alertRecordRepository.findByReference(reference).ifPresent(alert -> {
            alert.setStatus(status);
            if (status == AlertStatus.ACKNOWLEDGED) {
                alert.setAcknowledgedBy(actor);
                alert.setAcknowledgedAt(at);
            } else if (status == AlertStatus.RESOLVED) {
                alert.setResolvedBy(actor);
                alert.setResolvedAt(at);
                alert.setResolutionNote(note);
            }
            alert.setCreatedAt(at.minusMinutes(5));
            alertRecordRepository.save(alert);
        });
    }

    private BigDecimal bd(double value) {
        return BigDecimal.valueOf(value);
    }

    private void seedAuditLogs() {
        if (auditLogRepository.count() > 0) return;

        audit("admin", "SYSTEM_BOOT", "System", "1", "Application started with demo profile");
        audit("demo.supervisor", "LOGIN", "User", "8", "Successful demo login");
        audit("demo.officer", "CUSTOMER_SEARCH", "Customer", "RC4410155", "Searched customer by name");
        audit("demo.manager", "UNLOCK_APPROVE", "UnlockRequest", "3", "Approved unlock for account 1000678901");
        audit("demo.compliance", "SMS_VIEW", "SmsMessage", "0", "Reviewed outbound SMS log");
    }

    private void audit(String actor, String action, String entityType, String entityId, String detail) {
        AuditLog entry = new AuditLog();
        entry.setActorUsername(actor);
        userRepository.findByUsername(actor).ifPresent(user -> entry.setBranchCode(user.getBranchCode()));
        entry.setAction(action);
        entry.setEntityType(entityType);
        entry.setEntityId(entityId);
        entry.setDetail(detail);
        entry.setIpAddress("127.0.0.1");
        entry.setUserAgent("Seed");
        entry.setCreatedAt(LocalDateTime.now().minusHours(4));
        auditLogRepository.save(entry);
    }
}
