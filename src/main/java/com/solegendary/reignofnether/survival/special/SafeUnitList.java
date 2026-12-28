package com.solegendary.reignofnether.survival.special;

import java.util.*;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * A list of units that is safe to loop over while it changes. Loops run over a snapshot, so a unit joining or dying while
 * the list is being drawn or ticked can't crash the game with a ConcurrentModificationException.
 */
public class SafeUnitList<E> extends ArrayList<E> {
    @SuppressWarnings("unchecked")
    private List<E> snapshot() { return (List<E>) Arrays.asList(toArray()); }

    @Override public Iterator<E> iterator() { return snapshot().iterator(); }
    @Override public Spliterator<E> spliterator() { return snapshot().spliterator(); }
    @Override public void forEach(Consumer<? super E> action) { snapshot().forEach(action); }

    @Override public synchronized Object[] toArray() { return super.toArray(); }
    @Override public synchronized <T> T[] toArray(T[] a) { return super.toArray(a); }
    @Override public synchronized int size() { return super.size(); }
    @Override public synchronized boolean isEmpty() { return super.isEmpty(); }
    @Override public synchronized boolean contains(Object o) { return super.contains(o); }
    @Override public synchronized int indexOf(Object o) { return super.indexOf(o); }
    @Override public synchronized E get(int i) { return super.get(i); }
    @Override public synchronized E set(int i, E e) { return super.set(i, e); }
    @Override public synchronized boolean add(E e) { return super.add(e); }
    @Override public synchronized void add(int i, E e) { super.add(i, e); }
    @Override public synchronized boolean addAll(Collection<? extends E> c) { return super.addAll(c); }
    @Override public synchronized E remove(int i) { return super.remove(i); }
    @Override public synchronized boolean remove(Object o) { return super.remove(o); }
    @Override public synchronized boolean removeAll(Collection<?> c) { return super.removeAll(c); }
    @Override public synchronized boolean retainAll(Collection<?> c) { return super.retainAll(c); }
    @Override public synchronized boolean removeIf(Predicate<? super E> p) { return super.removeIf(p); }
    @Override public synchronized void clear() { super.clear(); }
    @Override public synchronized void sort(Comparator<? super E> c) { super.sort(c); }
}
