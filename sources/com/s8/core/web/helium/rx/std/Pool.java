package com.s8.core.web.helium.rx.std;

import java.io.IOException;

import com.s8.core.web.helium.HeException;



/**
 * 
 * This class is NOT thread safe and only intended to be used inside the server main loop.
 * 
 * There is not intent to keep the pool bounded, quite the opposite. The application layer msut ensure that the 
 * number of elements remains bounded.
 * 
 * 
 * 
 * 
 * @param <E>
 */
class Pool<E> {
	
	@FunctionalInterface
	public interface ArrayGenerator<E> {
		
		/**
		 * @param n : the required size of the array
		 * @return an array of size n;
		 */
		public E[] generate(int n);
		
	}
	
	
	
	@FunctionalInterface
	public interface Consumer<E> {
		
		
		/**
		 * 
		 * @param element
		 * @return true if the element has to be deleted
		 */
		public boolean consume(E element);
		
	}
	
	
	public static final int MIN_SIZE = 8; 
	
	private final ArrayGenerator<E> arrayGenerator;
	
	private E[] array;

	
	/**
	 * Better to maintain it even
	 */
	private int length;
	
	private int nextIndex;

	private int nElementsDeleted;
	
	
	public Pool(ArrayGenerator<E> generator, int n) {
		super();
		
		/* rectify so that size is even and greater than the min size  */
		n = 2 * ((n/2) + 1);
		if(n < MIN_SIZE) { n = MIN_SIZE; }
		
		this.arrayGenerator = generator;
		this.array = generator.generate(n);
		this.length = n;
		this.nextIndex = 0;
		this.nElementsDeleted = 0;
	}


	/**
	 * Note: Pool.add() never reuses nulled slots. This is by design. 
	 * We can trigger resizing as soon as a single element is requested for removal.
	 * @param element
	 * @throws HeException when attempting to insert a null element
	 */
	public void add(E element) throws IOException {
		if(element != null) {
			/* extend if required */
			if(nextIndex >= length) { 
				int extendedLength = 2 * length;
				E[] extendedArray = arrayGenerator.generate(extendedLength);
				for(int i = 0; i < length; i++) { extendedArray[i] = array[i]; }
				array = extendedArray;
				length = extendedLength;
			}
			
			array[nextIndex++] = element;
		}
		else {
			throw new IOException("Cannot add null element into a pool");
		}
	}

	
	
	/**
	 * 
	 * @param consumer
	 */
	public void traverse(Consumer<E> consumer) {
		for(int i=0; i<length; i++) {
			E element = array[i];
			if(element != null) {
				boolean isDeleted = consumer.consume(element);
				if(isDeleted) {
					array[i] = null;
					nElementsDeleted++;
				}	
			}
		}
		
		
		/**
		 * Shrink array if it becomes too sparse
		 * nElementsDeleted > length /2 (but we avoid division)
		 */
		if(2 * nElementsDeleted > length && length > 2 * MIN_SIZE) {
			int shrunkLength = length / 2;
			int sNextIndex = 0;
			E[] shrunkArray = arrayGenerator.generate(shrunkLength);
			for(int i = 0; i < length; i++) {
				E element = array[i];
				if(element != null) {
					shrunkArray[sNextIndex++] = element;
				}
			}
			nElementsDeleted = 0;
			array = shrunkArray;
			length = shrunkLength;
			nextIndex = sNextIndex;
		}
	}
	
	
	
}
