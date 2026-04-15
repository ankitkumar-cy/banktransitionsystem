import java.util.*;

/**
 * Represents a single financial transaction.
 */
class Transaction {
    enum Type { DEPOSIT, WITHDRAWAL, TRANSFER_IN, TRANSFER_OUT, UNDO_ACTION, LOAN_CREDIT }
    
    private final Type type;
    private final double amount;
    private final String timestamp;
    private final String description;

    public Transaction(Type type, double amount, String description) {
        this.type = type;
        this.amount = amount;
        this.description = description;
        this.timestamp = new Date().toString();
    }

    public Type getType() { return type; }
    public double getAmount() { return amount; }

    @Override
    public String toString() {
        return String.format("[%s] %-15s: $%.2f (%s)", timestamp, type, amount, description);
    }
}

/**
 * Manages individual account data, balance, and undo functionality.
 */
class Account {
    private final String accountNumber;
    private final String accountHolder;
    private double balance;
    private final List<Transaction> history;
    private final Stack<Transaction> undoStack;

    public Account(String accountNumber, String accountHolder, double initialDeposit) {
        this.accountNumber = accountNumber;
        this.accountHolder = accountHolder;
        this.balance = initialDeposit;
        this.history = new ArrayList<>();
        this.undoStack = new Stack<>();
        
        recordTransaction(Transaction.Type.DEPOSIT, initialDeposit, "Initial Deposit", false);
    }

    public String getAccountNumber() { return accountNumber; }
    public String getAccountHolder() { return accountHolder; }
    public double getBalance() { return balance; }

    private void recordTransaction(Transaction.Type type, double amount, String desc, boolean isUndo) {
        Transaction t = new Transaction(type, amount, desc);
        history.add(t);
        // Only push to undo stack if it's a primary action (not an undo or a system credit like a loan)
        if (!isUndo && type != Transaction.Type.LOAN_CREDIT) {
            undoStack.push(t);
        }
    }

    public void deposit(double amount) {
        if (amount <= 0) return;
        balance += amount;
        recordTransaction(Transaction.Type.DEPOSIT, amount, "Manual Deposit", false);
        System.out.printf("Successfully deposited $%.2f. New balance: $%.2f\n", amount, balance);
    }

    public boolean withdraw(double amount) {
        if (amount <= 0) return false;
        if (amount > balance) {
            System.out.println("Error: Insufficient funds.");
            return false;
        }
        balance -= amount;
        recordTransaction(Transaction.Type.WITHDRAWAL, amount, "Manual Withdrawal", false);
        System.out.printf("Successfully withdrew $%.2f. New balance: $%.2f\n", amount, balance);
        return true;
    }

    public void transferOut(double amount, String targetId) {
        balance -= amount;
        recordTransaction(Transaction.Type.TRANSFER_OUT, amount, "Transfer to " + targetId, false);
    }

    public void transferIn(double amount, String sourceId) {
        balance += amount;
        recordTransaction(Transaction.Type.TRANSFER_IN, amount, "Transfer from " + sourceId, false);
    }

    public void applyLoanCredit(double amount) {
        balance += amount;
        recordTransaction(Transaction.Type.LOAN_CREDIT, amount, "Approved Loan Credit", false);
    }

    public void undoLastTransaction() {
        if (undoStack.isEmpty()) {
            System.out.println("No transactions to undo.");
            return;
        }

        Transaction last = undoStack.pop();
        switch (last.getType()) {
            case DEPOSIT:
            case TRANSFER_IN:
                balance -= last.getAmount();
                break;
            case WITHDRAWAL:
            case TRANSFER_OUT:
                balance += last.getAmount();
                break;
            default:
                break;
        }
        recordTransaction(Transaction.Type.UNDO_ACTION, last.getAmount(), "Reversed: " + last.getType(), true);
        System.out.println("Undo Successful. New balance: $" + balance);
    }

    public void printHistory() {
        System.out.println("\n--- Transaction History for " + accountHolder + " (" + accountNumber + ") ---");
        for (Transaction t : history) System.out.println(t);
    }
}

/**
 * Manages multiple accounts and the Loan Queue.
 */
class BankManager {
    private final Map<String, Account> accounts = new HashMap<>();
    private final Queue<LoanRequest> loanQueue = new LinkedList<>();

    static class LoanRequest {
        String accountId;
        double amount;
        LoanRequest(String id, double amt) { this.accountId = id; this.amount = amt; }
    }

    public void createAccount(String id, String name, double initial) {
        if (accounts.containsKey(id)) {
            System.out.println("Error: Account ID already exists.");
            return;
        }
        accounts.put(id, new Account(id, name, initial));
        System.out.println("Account created successfully!");
    }

    public Account getAccount(String id) {
        return accounts.get(id);
    }

    public void transferFunds(String fromId, String toId, double amount) {
        Account from = accounts.get(fromId);
        Account to = accounts.get(toId);

        if (from == null || to == null) {
            System.out.println("Error: One or both accounts not found.");
            return;
        }
        if (from.getBalance() < amount) {
            System.out.println("Error: Insufficient funds for transfer.");
            return;
        }

        from.transferOut(amount, toId);
        to.transferIn(amount, fromId);
        System.out.println("Transfer of $" + amount + " successful.");
    }

    public void requestLoan(String id, double amount) {
        if (!accounts.containsKey(id)) {
            System.out.println("Error: Account not found.");
            return;
        }
        loanQueue.add(new LoanRequest(id, amount));
        System.out.println("Loan request of $" + amount + " queued for ID: " + id);
    }

    public void processNextLoan() {
        if (loanQueue.isEmpty()) {
            System.out.println("No pending loan requests.");
            return;
        }
        LoanRequest request = loanQueue.poll();
        Account acc = accounts.get(request.accountId);
        acc.applyLoanCredit(request.amount);
        System.out.println("Loan processed for " + acc.getAccountHolder() + ". Account credited with $" + request.amount);
    }
}

/**
 * Main application entry point with a console menu.
 */
public class BankSystem {
    public static void main(String[] args) {
        BankManager bank = new BankManager();
        Scanner scanner = new Scanner(System.in);
        boolean running = true;

        System.out.println("=== Welcome to the Java Bank Management System ===");

        while (running) {
            System.out.println("\n1. Create Account  2. Deposit  3. Withdraw  4. Transfer");
            System.out.println("5. Undo (Stack)    6. History  7. Request Loan 8. Process Loan 9. Exit");
            System.out.print("Choose option: ");

            try {
                int choice = Integer.parseInt(scanner.nextLine());
                switch (choice) {
                    case 1:
                        System.out.print("ID: "); String id = scanner.nextLine();
                        System.out.print("Name: "); String name = scanner.nextLine();
                        System.out.print("Initial: "); double init = Double.parseDouble(scanner.nextLine());
                        bank.createAccount(id, name, init);
                        break;
                    case 2:
                        System.out.print("Account ID: "); Account dAcc = bank.getAccount(scanner.nextLine());
                        if (dAcc != null) {
                            System.out.print("Amount: "); dAcc.deposit(Double.parseDouble(scanner.nextLine()));
                        } else System.out.println("Not found.");
                        break;
                    case 3:
                        System.out.print("Account ID: "); Account wAcc = bank.getAccount(scanner.nextLine());
                        if (wAcc != null) {
                            System.out.print("Amount: "); wAcc.withdraw(Double.parseDouble(scanner.nextLine()));
                        } else System.out.println("Not found.");
                        break;
                    case 4:
                        System.out.print("From ID: "); String fId = scanner.nextLine();
                        System.out.print("To ID: "); String tId = scanner.nextLine();
                        System.out.print("Amount: "); double amt = Double.parseDouble(scanner.nextLine());
                        bank.transferFunds(fId, tId, amt);
                        break;
                    case 5:
                        System.out.print("Account ID: "); Account uAcc = bank.getAccount(scanner.nextLine());
                        if (uAcc != null) uAcc.undoLastTransaction();
                        break;
                    case 6:
                        System.out.print("Account ID: "); Account hAcc = bank.getAccount(scanner.nextLine());
                        if (hAcc != null) hAcc.printHistory();
                        break;
                    case 7:
                        System.out.print("Account ID: "); String lId = scanner.nextLine();
                        System.out.print("Loan Amount: "); double lAmt = Double.parseDouble(scanner.nextLine());
                        bank.requestLoan(lId, lAmt);
                        break;
                    case 8:
                        bank.processNextLoan();
                        break;
                    case 9:
                        running = false;
                        break;
                    default:
                        System.out.println("Invalid choice.");
                }
            } catch (Exception e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
        scanner.close();
    }
}


