import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantLock;

class MyThread extends Thread {
    MyThread(String name) { super(name); }

    @Override
    public void run() { MyRunnable.print(); }
}

class MyRunnable implements Runnable {
    static void print() {
        for (int i = 1; i <= 10; i++) {
            System.out.println(Thread.currentThread().getName() + ": " + i);
            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }

    @Override
    public void run() { print(); }
}

interface Count {
    void increment();
    int getCount();
}

class Counter implements Count {
    private int value;

    public synchronized void increment() { value += 1; }
    public synchronized int getCount() { return value; }
}

class LockCounter implements Count {
    private int count;
    private final ReentrantLock lock = new ReentrantLock();

    public void increment() {
        lock.lock();
        try { count++; } finally { lock.unlock(); }
    }

    public int getCount() {
        lock.lock();
        try { return count; } finally { lock.unlock(); }
    }
}

class AtomicCounter implements Count {
    private final AtomicInteger count = new AtomicInteger();

    public void increment() { count.incrementAndGet(); }
    public int getCount() { return count.get(); }
}

class BankAccount {
    private int balance;
    private boolean opened = true;

    BankAccount(int balance) {
        if (balance < 0) throw new IllegalArgumentException("Отрицательный баланс");
        this.balance = balance;
    }

    public synchronized boolean deposit(int amount) {
        if (!opened || amount <= 0 || amount > Integer.MAX_VALUE - balance) return false;
        balance += amount;
        return true;
    }

    public synchronized boolean withdraw(int amount) {
        if (!opened || amount <= 0 || amount > balance) return false;
        balance -= amount;
        return true;
    }

    public synchronized int getBalance() { return balance; }

    public synchronized boolean close() {
        if (balance != 0 || !opened) return false;
        opened = false;
        return true;
    }
}

class DepositThread extends Thread {
    private final BankAccount account;
    DepositThread(BankAccount account) { this.account = account; }
    @Override
    public void run() { System.out.println("Пополнение: " + account.deposit(200)); }
}

class WithdrawThread extends Thread {
    private final BankAccount account;
    WithdrawThread(BankAccount account) { this.account = account; }
    @Override
    public void run() { System.out.println("Снятие: " + account.withdraw(100)); }
}

public class LZ121 {
    public static int test(Count count, int size, int repeats) throws InterruptedException {
        Thread[] threads = new Thread[size];
        for (int i = 0; i < size; i++) {
            threads[i] = new Thread(() -> {
                for (int j = 0; j < repeats; j++) count.increment();
            });
            threads[i].start();
        }
        for (int i = threads.length - 1; i >= 0; i--) threads[i].join();
        System.out.println(count.getClass().getSimpleName() + ": ожидается " + size * repeats
                + ", получено " + count.getCount());
        if (count.getCount() != size * repeats) throw new IllegalStateException("Ошибка счётчика");
        return count.getCount();
    }

    public static void main(String[] args) throws InterruptedException {
        Thread[] threads = new Thread[3];
        for (int i = 0; i < 3; i++) {
            threads[i] = new MyThread("Thread-" + (i + 1));
            threads[i].start();
        }
        for (int i = threads.length - 1; i >= 0; i--) threads[i].join();
        for (int i = 0; i < 3; i++) {
            threads[i] = new Thread(new MyRunnable(), "Runnable-" + (i + 1));
            threads[i].start();
        }
        for (int i = threads.length - 1; i >= 0; i--) threads[i].join();
        test(new LockCounter(), 10, 1000);
        for (int run = 0; run < 3; run++) {
            test(new Counter(), 10, 1000);
            test(new AtomicCounter(), 10, 1000);
            test(new Counter(), 3, 7);
            test(new AtomicCounter(), 3, 7);
        }
        BankAccount account = new BankAccount(1000);
        Thread deposit = new DepositThread(account);
        Thread withdraw = new WithdrawThread(account);
        deposit.start(); withdraw.start();
        deposit.join(); withdraw.join();
        System.out.println("Баланс: " + account.getBalance());
        System.out.println("Снятие сверх остатка: " + account.withdraw(2000));
        System.out.println("Пополнение нулём: " + account.deposit(0));
        if (account.getBalance() != 1100) throw new IllegalStateException("Ошибка баланса");
    }
}
