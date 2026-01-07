import java.util.*;

class User {
    private final String userId;
    private final String name;

    public User(String userId, String name) {
        this.userId = userId;
        this.name = name;
    }

    public String getUserId() { return userId; }
    public String getName() { return name; }
}

class Product {
    private final String productId;
    private final String sellerId;
    private final String name;
    private final int minPrice;
    private boolean active;

    public Product(String productId, String sellerId, String name, int minPrice) {
        this.productId = productId;
        this.sellerId = sellerId;
        this.name = name;
        this.minPrice = minPrice;
        this.active = true;
    }

    public String getProductId() { return productId; }
    public String getSellerId() { return sellerId; }
    public String getName() { return name; }
    public int getMinPrice() { return minPrice; }
    public boolean isActive() { return active; }
    public void markSold() { this.active = false; }
}

// POJO: Bid
class Bid {
    private final String productId;
    private final String buyerId;
    private int amount;

    public Bid(String productId, String buyerId, int amount) {
        this.productId = productId;
        this.buyerId = buyerId;
        this.amount = amount;
    }

    public String getProductId() { return productId; }
    public String getBuyerId() { return buyerId; }
    public int getAmount() { return amount; }
    public void updateAmount(int newAmount) { this.amount = newAmount; }
}

// Repository simulation (In-memory storage)
class MemoryStore {
    public static Map<String, User> users = new HashMap<>();
    public static Map<String, Product> products = new HashMap<>();
    public static Map<String, List<Bid>> bids = new HashMap<>(); // productId → list of bids
    public static List<String> salesLog = new ArrayList<>();
}

// Services
class UserService {
    public void registerUser(User user) {
        MemoryStore.users.put(user.getUserId(), user);
        System.out.println("User registered: " + user.getName());
    }
}

class ProductService {
    public void postProduct(Product product) {
        if (!MemoryStore.users.containsKey(product.getSellerId())) {
            System.out.println("Error: Seller does not exist.");
            return;
        }
        MemoryStore.products.put(product.getProductId(), product);
        System.out.println("Product posted: " + product.getName() + " | Min Price: " + product.getMinPrice());
    }

    public Product getProduct(String productId) {
        return MemoryStore.products.get(productId);
    }
}

class BiddingService {
    public void placeOrUpdateBid(String productId, String buyerId, int amount) {
        Product product = MemoryStore.products.get(productId);

        if (product == null) {
            System.out.println("Error: Product does not exist.");
            return;
        }
        if (!product.isActive()) {
            System.out.println("Error: Product already sold.");
            return;
        }
        if (!MemoryStore.users.containsKey(buyerId)) {
            System.out.println("Error: Buyer does not exist.");
            return;
        }
        if (product.getSellerId().equals(buyerId)) {
            System.out.println("Error: Seller cannot bid on own product.");
            return;
        }
        if (amount < product.getMinPrice()) {
            System.out.println("Error: Bid below minimum price.");
            return;
        }

        MemoryStore.bids.putIfAbsent(productId, new ArrayList<>());
        List<Bid> bidList = MemoryStore.bids.get(productId);

        for (Bid b : bidList) {
            if (b.getBuyerId().equals(buyerId)) {
                b.updateAmount(amount);
                System.out.println("Bid updated by " + buyerId + " to amount: " + amount);
                sortBids(productId);
                return;
            }
        }

        bidList.add(new Bid(productId, buyerId, amount));
        System.out.println("Bid placed by " + buyerId + " on " + product.getName() + " | Amount: " + amount);
        sortBids(productId);
    }

    public void withdrawBid(String productId, String buyerId) {
        List<Bid> bidList = MemoryStore.bids.get(productId);
        if (bidList == null) {
            System.out.println("Error: No bids on this product.");
            return;
        }

        Iterator<Bid> iterator = bidList.iterator();
        boolean removed = false;

        while (iterator.hasNext()) {
            Bid b = iterator.next();
            if (b.getBuyerId().equals(buyerId)) {
                iterator.remove();
                removed = true;
                System.out.println("Bid withdrawn by " + buyerId);
                removed = true;
                break;
            }
        }

        if (!removed) {
            System.out.println("Error: No bid exists for this buyer-product pair.");
            return;
        }

        if (bidList.isEmpty()) {
            MemoryStore.bids.remove(productId);
            System.out.println("No bids left for product.");
            return;
        }

        sortBids(productId);
    }

    public void viewBids(String productId, String sellerId) {
        Product product = MemoryStore.products.get(productId);
        if (product == null) {
            System.out.println("Error: Product not found.");
            return;
        }
        if (!product.getSellerId().equals(sellerId)) {
            System.out.println("Error: Only seller can view bids.");
            return;
        }

        List<Bid> bidList = MemoryStore.bids.get(productId);
        if (bidList == null || bidList.isEmpty()) {
            System.out.println("No bids have been placed yet on " + product.getName());
            return;
        }

        System.out.println("Bids for " + product.getName() + " (Highest → Lowest):");
        for (Bid b : bidList) {
            System.out.println("- " + MemoryStore.users.get(b.getBuyerId()).getName() + " : " + b.getAmount());
        }
    }

    public void acceptHighestBid(String productId, String sellerId) {
        Product product = MemoryStore.products.get(productId);

        if (product == null) {
            System.out.println("Error: Product does not exist.");
            return;
        }
        if (!product.isActive()) {
            System.out.println("Error: Product already sold.");
            return;
        }
        if (!product.getSellerId().equals(sellerId)) {
            System.out.println("Error: Only seller can accept bid.");
            return;
        }

        List<Bid> bidList = MemoryStore.bids.get(productId);
        if (bidList == null || bidList.isEmpty()) {
            System.out.println("Error: No bids to accept.");
            return;
        }

        Bid highest = bidList.get(0);
        product.markSold();
        MemoryStore.products.remove(productId);
        MemoryStore.bids.remove(productId);

        String saleRecord = "Product '" + product.getName() + "' sold to " +
                MemoryStore.users.get(highest.getBuyerId()).getName() +
                " for amount: " + highest.getAmount();
        MemoryStore.salesLog.add(saleRecord);
        System.out.println(saleRecord);
    }

    private void sortBids(String productId) {
        List<Bid> bidList = MemoryStore.bids.get(productId);
        bidList.sort((b1, b2) -> Integer.compare(b2.getAmount(), b1.getAmount()));
    }
}

// Driver class
public class BiddingPlatformDriver {
    public static void main(String[] args) {
        UserService userService = new UserService();
        ProductService productService = new ProductService();
        BiddingService biddingService = new BiddingService();

        // Register Users
        userService.registerUser(new User("U1", "Alice (Seller)"));
        userService.registerUser(new User("U2", "Bob (Buyer)"));
        userService.registerUser(new User("U3", "Charlie (Buyer)"));

        // Seller posts product
        productService.postProduct(new Product("P1", "U1", "Laptop", 500));

        // Buyers place bids
        biddingService.placeOrUpdateBid("P1", "U2", 550);
        biddingService.placeOrUpdateBid("P1", "U3", 600);

        // Update bid
        biddingService.placeOrUpdateBid("P1", "U2", 650);

        // Seller views bids
        biddingService.viewBids("P1", "U1");

        // Withdraw bid
        biddingService.withdrawBid("P1", "U3");

        // View updated bids
        biddingService.viewBids("P1", "U1");

        // Accept highest bid
        biddingService.acceptHighestBid("P1", "U1");

        // Buyer tries bidding again
        biddingService.placeOrUpdateBid("P1", "U3", 700);
    }
}
