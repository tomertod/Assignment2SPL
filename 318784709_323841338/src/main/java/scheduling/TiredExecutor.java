package scheduling;

import java.util.concurrent.PriorityBlockingQueue;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public class TiredExecutor {

    private final TiredThread[] workers;
    private final PriorityBlockingQueue<TiredThread> idleMinHeap = new PriorityBlockingQueue<>();
    private final AtomicInteger inFlight = new AtomicInteger(0);

    public TiredExecutor(int numThreads) {
    if (numThreads <= 0) {
        throw new IllegalArgumentException("Number of threads must be positive.");
    }
    
    workers = new TiredThread[numThreads];
    for (int i = 0; i < numThreads; i++) {
        double fatigueFactor = 0.5 + Math.random(); 
        
        TiredThread worker = new TiredThread(i, fatigueFactor);
        workers[i] = worker;
        idleMinHeap.add(worker);
        worker.start();
    }
}

    public void submit(Runnable task) {
    if (task == null) {
        throw new IllegalArgumentException("Task cannot be null.");
    }
    try {
        TiredThread worker = idleMinHeap.take(); // if all workers are busy, the submitter thread 
            // will wait here until a worker returns to the heap via the finally block
        
        Runnable wrappedTask = () -> {
            try {
                task.run();
            } finally {
                idleMinHeap.add(worker);
                
                if (inFlight.decrementAndGet() == 0) {
                    synchronized (inFlight) { // required to use notifyAll,
                        // this wakes up the thread waiting in submitAll
                        inFlight.notifyAll();
                    }
                }
            }
        };

        inFlight.incrementAndGet();
        try {
            worker.newTask(wrappedTask);
        } catch (Exception e) {
            inFlight.decrementAndGet();
            idleMinHeap.add(worker); 
            throw e;
        }
    } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
    }
}


    public void submitAll(Iterable<Runnable> tasks) {
        // TODO: submit tasks one by one and wait until all finish
        for(Runnable task : tasks) {
            submit(task);
        }
        synchronized (inFlight) { // we synchronize on the inFlight object to use the wait/notify mechanism
        while (inFlight.get() > 0) {
            try {
                inFlight.wait(); // the thread releases the lock and waits to be notified by the last worker
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }
    }

    public void shutdown() throws InterruptedException {
        // TODO
        for(TiredThread worker : workers) {
            worker.shutdown();
        }
        for(TiredThread worker : workers) {
            worker.join(); // join blocks the caller until the specific worker thread finishes its run loop.
        }
    }

   public synchronized String getWorkerReport() {
    String report = "";
    for (TiredThread worker : workers) {
        report += "Worker ID: " + worker.getWorkerId() + 
                  " | Fatigue: " + String.format("%.2f", worker.getFatigue()) + 
                  " | Time Used: " + worker.getTimeUsed() + " ns" + 
                  " | Time Idle: " + worker.getTimeIdle() + " ns" + 
                  "\n";
    }
    return report;
    }
}
