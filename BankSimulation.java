import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.locks.ReentrantLock;
import java.util.concurrent.ThreadLocalRandom;

public class BankSimulation {
    public static void main(String[] args) throws InterruptedException {
        Bank bank = new Bank();
         
        for (int i = 1; i <= 5; i++) {
            bank.addAccount(new Account(i, 1000));
        }

        ExecutorService executor = Executors.newFixedThreadPool(10);

         
        for (int i = 0; i < 20; i++) {
            executor.submit(() -> {
                int fromId = ThreadLocalRandom.current().nextInt(1, 6);
                int toId;
                do {
                    toId = ThreadLocalRandom.current().nextInt(1, 6);
                } while (toId == fromId);  
                long amount = ThreadLocalRandom.current().nextLong(50, 300);
                bank.transfer(fromId, toId, amount);
            });
        }

        executor.shutdown();
        while (!executor.isTerminated()) {
            Thread.sleep(100);
        }

        bank.printAllAccounts();
    }
}

final class Account {
    private final int id;
    private long balance;
    private final ReentrantLock lock = new ReentrantLock();

    public Account(int id, long balance) {
        this.id = id;
        this.balance = balance;
    }

    public int getId() { return id; }

    public long getBalance() { 
        lock.lock();
        try {
            return balance;
        } finally {
            lock.unlock();
        }
    }

    public void deposit(long amount) {
        lock.lock();
        try {
            balance += amount;
        } finally {
            lock.unlock();
        }
    }

    public boolean withdraw(long amount) {
        lock.lock();
        try {
            if (balance < amount) return false;
            balance -= amount;
            return true;
        } finally {
            lock.unlock();
        }
    }

    public ReentrantLock getLock() { return lock; }
}

class Bank {
    private final Map<Integer, Account> accounts = new ConcurrentHashMap<>();

    public void addAccount(Account account) { accounts.put(account.getId(), account); }

    public boolean transfer(int fromId, int toId, long amount) {
        Account from = accounts.get(fromId);
        Account to = accounts.get(toId);

      
        Account first = from.getId() < to.getId() ? from : to;
        Account second = from.getId() < to.getId() ? to : from;

        first.getLock().lock();
        try {
            second.getLock().lock();
            try {
                if (!from.withdraw(amount)) {
                    System.out.println("Insufficient funds in account " + fromId);
                    return false;
                }
                to.deposit(amount);
                System.out.println("Transferred " + amount + " from " + fromId + " to " + toId);
                return true;
            } finally {
                second.getLock().unlock();
            }
        } finally {
            first.getLock().unlock();
        }
    }

    public void printAllAccounts() {
        System.out.println("\n--- Final Account Balances ---");
        accounts.values().forEach(acc -> System.out.println(
                "Account " + acc.getId() + " -> Balance: " + acc.getBalance()
        ));
    }
}
