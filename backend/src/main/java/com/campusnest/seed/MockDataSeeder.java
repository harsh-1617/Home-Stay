package com.campusnest.seed;

import com.campusnest.entity.Amenity;
import com.campusnest.entity.College;
import com.campusnest.entity.GenderPolicy;
import com.campusnest.entity.Locality;
import com.campusnest.entity.Photo;
import com.campusnest.entity.Property;
import com.campusnest.entity.PropertyStatus;
import com.campusnest.entity.PropertyType;
import com.campusnest.entity.Role;
import com.campusnest.entity.Room;
import com.campusnest.entity.RoomType;
import com.campusnest.entity.User;
import com.campusnest.repository.AmenityRepository;
import com.campusnest.repository.CollegeRepository;
import com.campusnest.repository.LocalityRepository;
import com.campusnest.repository.PhotoRepository;
import com.campusnest.repository.PropertyRepository;
import com.campusnest.repository.RoomRepository;
import com.campusnest.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Seeds believable demo data. Run with profiles "dev,seed".
 * Safe to run twice: every section checks for existing rows first.
 */
@Component
@Profile("seed")
public class MockDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(MockDataSeeder.class);

    private static final String[][] LOCALITIES = {
            {"Alkapuri", "22.3105", "73.1725"},
            {"Sayajigunj", "22.3130", "73.1870"},
            {"Fatehgunj", "22.3175", "73.1900"},
            {"Akota", "22.2970", "73.1690"},
            {"Karelibaug", "22.3250", "73.1960"},
            {"Manjalpur", "22.2730", "73.1850"},
            {"Gotri", "22.3230", "73.1370"},
            {"Sama", "22.3400", "73.1900"},
    };

    private static final String[][] COLLEGES = {
            {"The Maharaja Sayajirao University of Baroda", "22.3100", "73.1850"},
            {"Parul University", "22.2880", "73.3630"},
            {"Navrachana University", "22.2930", "73.1250"},
            {"ITM Institute of Technology and Management", "22.3100", "73.1800"},
            {"GSFC University", "22.2960", "73.1420"},
    };

    private static final String[][] AMENITIES = {
            {"wifi", "WiFi"},
            {"ac", "Air conditioning"},
            {"parking", "Parking"},
            {"laundry", "Laundry"},
            {"mess", "Mess / meals"},
            {"gym", "Gym"},
            {"water_24x7", "24x7 water"},
            {"security", "Security"},
            {"power_backup", "Power backup"},
            {"housekeeping", "Housekeeping"},
    };

    private record PropertyTemplate(String title, PropertyType type, GenderPolicy gender, int localityIndex) {
    }

    private static final PropertyTemplate[] PROPERTIES = {
            new PropertyTemplate("Sunny 2BHK near Sayajigunj", PropertyType.FLAT, GenderPolicy.ANY, 1),
            new PropertyTemplate("Cozy PG for girls in Akota", PropertyType.PG, GenderPolicy.FEMALE_ONLY, 3),
            new PropertyTemplate("Modern studio flat in Alkapuri", PropertyType.FLAT, GenderPolicy.ANY, 0),
            new PropertyTemplate("Shared flat near MSU campus", PropertyType.FLAT, GenderPolicy.ANY, 1),
            new PropertyTemplate("Quiet hostel room in Fatehgunj", PropertyType.HOSTEL, GenderPolicy.ANY, 2),
            new PropertyTemplate("Spacious 3BHK house in Sama", PropertyType.HOUSE, GenderPolicy.ANY, 7),
            new PropertyTemplate("Budget PG in Karelibaug", PropertyType.PG, GenderPolicy.ANY, 4),
            new PropertyTemplate("Furnished room in Gotri", PropertyType.FLAT, GenderPolicy.ANY, 6),
            new PropertyTemplate("Premium flat in Alkapuri", PropertyType.FLAT, GenderPolicy.ANY, 0),
            new PropertyTemplate("Student hostel near Parul University", PropertyType.HOSTEL, GenderPolicy.ANY, 7),
            new PropertyTemplate("2BHK with balcony in Manjalpur", PropertyType.FLAT, GenderPolicy.ANY, 5),
            new PropertyTemplate("Girls PG with mess in Fatehgunj", PropertyType.PG, GenderPolicy.FEMALE_ONLY, 2),
            new PropertyTemplate("Boys hostel in Sayajigunj", PropertyType.HOSTEL, GenderPolicy.MALE_ONLY, 1),
            new PropertyTemplate("1BHK studio in Akota", PropertyType.FLAT, GenderPolicy.ANY, 3),
            new PropertyTemplate("Shared house near Navrachana", PropertyType.HOUSE, GenderPolicy.ANY, 6),
            new PropertyTemplate("PG near GSFC University", PropertyType.PG, GenderPolicy.ANY, 6),
            new PropertyTemplate("Family-style flat in Sama", PropertyType.FLAT, GenderPolicy.ANY, 7),
            new PropertyTemplate("Compact room in Karelibaug", PropertyType.PG, GenderPolicy.ANY, 4),
            new PropertyTemplate("Modern PG in Gotri", PropertyType.PG, GenderPolicy.ANY, 6),
            new PropertyTemplate("3BHK shared home in Manjalpur", PropertyType.HOUSE, GenderPolicy.ANY, 5),
    };

    private final UserRepository userRepository;
    private final LocalityRepository localityRepository;
    private final CollegeRepository collegeRepository;
    private final AmenityRepository amenityRepository;
    private final PropertyRepository propertyRepository;
    private final RoomRepository roomRepository;
    private final PhotoRepository photoRepository;

    @Value("${app.seed.demo-password:}")
    private String demoPassword;

    public MockDataSeeder(UserRepository userRepository,
                          LocalityRepository localityRepository,
                          CollegeRepository collegeRepository,
                          AmenityRepository amenityRepository,
                          PropertyRepository propertyRepository,
                          RoomRepository roomRepository,
                          PhotoRepository photoRepository) {
        this.userRepository = userRepository;
        this.localityRepository = localityRepository;
        this.collegeRepository = collegeRepository;
        this.amenityRepository = amenityRepository;
        this.propertyRepository = propertyRepository;
        this.roomRepository = roomRepository;
        this.photoRepository = photoRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (demoPassword == null || demoPassword.isBlank()) {
            throw new IllegalStateException(
                    "Set app.seed.demo-password (or DEMO_PASSWORD) before running the seed profile");
        }

        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

        List<User> owners = seedUsers(encoder);
        List<Locality> localities = seedLocalities();
        seedColleges();
        List<Amenity> amenities = seedAmenities();
        seedProperties(owners, localities, amenities);

        log.info("Seed summary: users={}, localities={}, colleges={}, amenities={}, properties={}, rooms={}, photos={}",
                userRepository.count(), localityRepository.count(), collegeRepository.count(),
                amenityRepository.count(), propertyRepository.count(), roomRepository.count(),
                photoRepository.count());
    }

    private List<User> seedUsers(BCryptPasswordEncoder encoder) {
        String hash = encoder.encode(demoPassword);

        User owner1 = ensureUser("owner@demo.com", Role.OWNER, "Rakesh Patel",
                "9825012345", null, true, hash);
        User owner2 = ensureUser("owner2@demo.com", Role.OWNER, "Meena Desai",
                "9825098765", null, true, hash);
        User owner3 = ensureUser("owner3@demo.com", Role.OWNER, "Imran Sheikh",
                "9825077777", null, true, hash);
        ensureUser("student@demo.com", Role.STUDENT, "Aarav Shah",
                "9825033333", "The Maharaja Sayajirao University of Baroda", false, hash);
        ensureUser("student2@demo.com", Role.STUDENT, "Diya Mehta",
                "9825044444", "Navrachana University", false, hash);
        ensureUser("admin@demo.com", Role.ADMIN, "CampusNest Admin",
                "9825055555", null, false, hash);

        return List.of(owner1, owner2, owner3);
    }

    private User ensureUser(String email, Role role, String fullName, String phone,
                            String collegeName, boolean ownerVerified, String passwordHash) {
        return userRepository.findByEmail(email).orElseGet(() -> {
            User user = new User();
            user.setEmail(email);
            user.setPasswordHash(passwordHash);
            user.setRole(role);
            user.setFullName(fullName);
            user.setPhone(phone);
            user.setCollegeName(collegeName);
            user.setOwnerVerified(ownerVerified);
            return userRepository.save(user);
        });
    }

    private List<Locality> seedLocalities() {
        List<Locality> localities = new ArrayList<>();
        for (String[] row : LOCALITIES) {
            Locality locality = localityRepository.findByName(row[0]).orElseGet(() -> {
                Locality created = new Locality();
                created.setName(row[0]);
                created.setLat(Double.parseDouble(row[1]));
                created.setLng(Double.parseDouble(row[2]));
                return localityRepository.save(created);
            });
            localities.add(locality);
        }
        return localities;
    }

    private void seedColleges() {
        for (String[] row : COLLEGES) {
            collegeRepository.findByName(row[0]).orElseGet(() -> {
                College college = new College();
                college.setName(row[0]);
                college.setLat(Double.parseDouble(row[1]));
                college.setLng(Double.parseDouble(row[2]));
                return collegeRepository.save(college);
            });
        }
    }

    private List<Amenity> seedAmenities() {
        List<Amenity> amenities = new ArrayList<>();
        for (String[] row : AMENITIES) {
            Amenity amenity = amenityRepository.findByCode(row[0]).orElseGet(() -> {
                Amenity created = new Amenity();
                created.setCode(row[0]);
                created.setLabel(row[1]);
                return amenityRepository.save(created);
            });
            amenities.add(amenity);
        }
        return amenities;
    }

    private void seedProperties(List<User> owners, List<Locality> localities, List<Amenity> amenities) {
        if (propertyRepository.count() > 0) {
            log.info("Properties already seeded, skipping property/room/photo seed");
            return;
        }

        Random random = new Random(42);
        LocalDate today = LocalDate.now();

        for (int i = 0; i < PROPERTIES.length; i++) {
            PropertyTemplate template = PROPERTIES[i];
            Locality locality = localities.get(template.localityIndex());
            PropertyType type = template.type();

            Property property = new Property();
            property.setOwner(owners.get(i % owners.size()));
            property.setLocality(locality);
            property.setTitle(template.title());
            property.setDescription(descriptionFor(type, locality.getName()));
            property.setAddressLine((10 + i) + ", " + locality.getName() + " Road, Vadodara");
            property.setLat(locality.getLat() + (random.nextDouble() - 0.5) * 0.008);
            property.setLng(locality.getLng() + (random.nextDouble() - 0.5) * 0.008);
            property.setPropertyType(type);
            property.setGenderPolicy(template.gender());
            property.setRules("No smoking indoors. Visitors allowed till 9 PM. "
                    + "Keep noise low after 10 PM. Rent is paid directly to the owner.");
            property.setStatus(PropertyStatus.PUBLISHED);
            property.setAvgRating(BigDecimal.ZERO);
            property.setReviewCount(0);

            int amenityCount = 3 + random.nextInt(4);
            for (int a = 0; a < amenityCount; a++) {
                property.getAmenities().add(amenities.get((i * 3 + a) % amenities.size()));
            }

            Property saved = propertyRepository.save(property);

            int roomCount = 1 + random.nextInt(3);
            for (int r = 0; r < roomCount; r++) {
                roomRepository.save(roomFor(saved, type, r, random, today));
            }

            int photoCount = 4 + random.nextInt(3);
            List<Photo> photos = new ArrayList<>();
            for (int p = 0; p < photoCount; p++) {
                Photo photo = new Photo();
                photo.setProperty(saved);
                photo.setStoragePath("https://picsum.photos/seed/campusnest-" + (i + 1) + "-" + (p + 1) + "/1600/900");
                photo.setThumbPath("https://picsum.photos/seed/campusnest-" + (i + 1) + "-" + (p + 1) + "/400/250");
                photo.setCaption("Photo " + (p + 1) + " of " + template.title());
                photo.setSortOrder(p);
                photo.setCover(p == 0);
                photos.add(photo);
            }
            photoRepository.saveAll(photos);
        }
    }

    private Room roomFor(Property property, PropertyType type, int index, Random random, LocalDate today) {
        boolean shared = type == PropertyType.PG || type == PropertyType.HOSTEL
                || (type == PropertyType.FLAT && random.nextInt(3) == 0);

        int bedsTotal = shared ? 2 + random.nextInt(3) : 1;
        int bedsAvailable = random.nextInt(bedsTotal + 1);
        int baseRent = switch (type) {
            case PG -> 5000;
            case HOSTEL -> 5500;
            case FLAT -> 9000;
            case HOUSE -> 16000;
        };
        int rent = baseRent + index * 1000 + random.nextInt(5) * 500;

        Room room = new Room();
        room.setProperty(property);
        room.setName(shared ? "Shared Room " + (char) ('A' + index) : "Room " + (index + 1));
        room.setRoomType(shared ? RoomType.SHARED : RoomType.PRIVATE);
        room.setBedsTotal(bedsTotal);
        room.setBedsAvailable(bedsAvailable);
        room.setMonthlyRent(BigDecimal.valueOf(rent));
        room.setDeposit(BigDecimal.valueOf((long) rent * (1 + random.nextInt(2))));
        room.setFurnished(random.nextBoolean());
        room.setAttachedBath(random.nextBoolean());
        room.setAc(type != PropertyType.HOSTEL && random.nextBoolean());
        room.setAvailableFrom(today.plusDays(random.nextInt(31)));
        room.setMinStayMonths(6);
        room.setLastConfirmedAt(Instant.now().minus(random.nextInt(11), ChronoUnit.DAYS));
        return room;
    }

    private String descriptionFor(PropertyType type, String locality) {
        return switch (type) {
            case PG -> "A friendly paying-guest home in " + locality
                    + " with meals, WiFi and housekeeping. Walking distance to local transport "
                    + "and a short ride to nearby colleges.";
            case HOSTEL -> "A managed student hostel in " + locality
                    + " with shared rooms, study space and 24x7 security. Ideal for first-year students.";
            case FLAT -> "A bright, well-kept flat in " + locality
                    + " with a functional kitchen, parking and easy access to shops and buses.";
            case HOUSE -> "A spacious independent house in " + locality
                    + " suited to a group of students. Large common area, parking and a quiet street.";
        };
    }
}
