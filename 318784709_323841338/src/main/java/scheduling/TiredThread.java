package scheduling;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

public class TiredThread extends Thread implements Comparable<TiredThread> {

    private static final Runnable POISON_PILL = () -> {}; // Special task to signal shutdown

    private final int id; // Worker index assigned by the executor
    private final double fatigueFactor; // Multiplier for fatigue calculation

    private final AtomicBoolean alive = new AtomicBoolean(true); // Indicates if the worker should keep running

    // Single-slot handoff queue; executor will put tasks here
    private final BlockingQueue<Runnable> handoff = new ArrayBlockingQueue<>(1);

    private final AtomicBoolean busy = new AtomicBoolean(false); // Indicates if the worker is currently executing a task

    private final AtomicLong timeUsed = new AtomicLong(0); // Total time spent executing tasks
    private final AtomicLong timeIdle = new AtomicLong(0); // Total time spent idle
    private final AtomicLong idleStartTime = new AtomicLong(0); // Timestamp when the worker became idle

    public TiredThread(int id, double fatigueFactor) {
        this.id = id;
        this.fatigueFactor = fatigueFactor;
        this.idleStartTime.set(System.nanoTime());
        setName(String.format("FF=%.2f", fatigueFactor));
    }

    public int getWorkerId() {
        return id;
    }

    public double getFatigue() {
        return fatigueFactor * timeUsed.get();
    }

    public boolean isBusy() {
        return busy.get();
    }

    public long getTimeUsed() {
        return timeUsed.get();
    }

    public long getTimeIdle() {
        return timeIdle.get();
    }

    /**
     * Assign a task to this worker.
     * This method is non-blocking: if the worker is not ready to accept a task,
     * it throws IllegalStateException.
     */
    public void newTask(Runnable task) {
       // TODO
       // offer provides non-blocking synchronization. If the queue 
       // is full, it returns false immediately instead of waiting, 
       // preventing the submitter thread from blocking
       if(!alive.get()) {
           throw new IllegalStateException("Worker is shut down and cannot accept new tasks.");
       }
         if(!handoff.offer(task)) {
              throw new IllegalStateException("Worker is not ready to accept a new task.");
       }
       long now = System.nanoTime();
       long start = idleStartTime.getAndSet(0);
       if(start != 0) {
           timeIdle.addAndGet(now - start);
       }
    }

    /**
     * Request this worker to stop after finishing current task.
     * Inserts a poison pill so the worker wakes up and exits.
     */
    public void shutdown() {
       // TODO
         alive.set(false);
         try {
                handoff.put(POISON_PILL); // ensures the POISON_PILL
                // is eventually accepted by the worker thread to signal termination
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt(); // restores the interrupted status 
                // so higher-level interrupt handlers can respond
         }
    }

    @Override
    public void run() {
       // TODO
       try {
        while(alive.get()) {
            Runnable task = handoff.take();
            if(task == POISON_PILL) {
                break;
            }
            busy.set(true);
            long startTime = System.nanoTime();
            try {
                task.run();
            } finally {
                long endTime = System.nanoTime();
                timeUsed.addAndGet(endTime - startTime);
                busy.set(false);
                idleStartTime.set(endTime);
            }
        }
       }
       catch (InterruptedException e) {
           Thread.currentThread().interrupt();
       }   
       finally { alive.set(false); } 
    }

    @Override
public int compareTo(TiredThread o) {
    double myFatigue = this.getFatigue();
    double otherFatigue = o.getFatigue();
    if (myFatigue < otherFatigue) return -1;
    if (myFatigue > otherFatigue) return 1;
    return Integer.compare(this.id, o.id); 
}
}