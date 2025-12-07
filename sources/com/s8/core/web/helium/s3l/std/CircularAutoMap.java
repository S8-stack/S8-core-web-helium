package com.s8.core.web.helium.s3l.std;

import java.lang.reflect.Array;


/**
 * 
 * @param <E>
 */
public class CircularAutoMap<E> {

	public final static long CUT_OFF = 1L << 62;
	
	private final E[] elements;

	private final int length;
	
	private long lastIndex;
	
	private int lastArrayPosition;
	
	
	@SuppressWarnings("unchecked")
	public CircularAutoMap(Class<E> type, int length) {
	
		elements = (E[]) Array.newInstance(type, length);
		this.length = length;
		
		lastArrayPosition = length - 1;
		lastIndex = CUT_OFF - 1;
	}
	
	
	
	public long append(E element) {
	
		lastArrayPosition++;
		if(lastArrayPosition >= length) { lastArrayPosition = 0; }
		
		lastIndex++;
		if(lastIndex >= CUT_OFF ) { lastIndex = 0; }
		
		elements[lastArrayPosition] = element;
		return lastIndex;
	}
	
	
	/**
	 * 
	 * 
	 * @param index
	 * @return
	 * 
	 * 
	 * For instance: 
	 * 
	 * STATE (t=0)
	 * array is like {0, 0, 0, element3(id=CUT_OFF-2), element4(id=CUT_OFF-1), element5(id=0), element6(id=1),  0}
	 * lastArrayPosition = 6
	 * lastIndex = 1
	 * 
	 * Putting element with index = 4
	 * int shift = (int) (index - lastIndex); => so shift = 3
	 * int position = lastArrayPosition + shift; if(position >= length) { position -= length; } => so position = 1
	 * 
	 * => works !
	 */
	public void put(long index, E element) {
		if(index < lastIndex) { lastIndex -= CUT_OFF; }
		int shift = (int) (index - lastIndex);
		if(shift >= length || shift < 0) { throw new IllegalArgumentException("index is out of the time range"); }
		int position = lastArrayPosition + shift;
		if(position >= length) { position -= length; }
		
		elements[position] = element;
		
		/* force update of the index */
		lastArrayPosition = position;
		lastIndex = index;
	}
	
	
	/**
	 * 
	 * @param index
	 * @return
	 * 
	 * 
	 * For instance: 
	 * 
	 * STATE (t=0)
	 * array is like {0, 0, 0, element3(id=CUT_OFF-2), element4(id=CUT_OFF-1), element5(id=0), element6(id=1),  0}
	 * lastArrayPosition = 6
	 * lastIndex = 1
	 * 
	 * Retrieving element with id=CUT_OFF-2
	 * if(index > lastIndex) { index -= CUT_OFF; } => so index = -2
	 * int shift = (int) ((lastIndex - index) % length); => so shift = 3
	 * int position = lastArrayPosition - shift; => so position = 3
	 * 
	 * => works !
	 * 
	 * 
	 *  STATE (t=0)
	 * array is like {0, 0, 0, element3(id=CUT_OFF-2), element4(id=CUT_OFF-1), element5(id=0), element6(id=1),  0}
	 * lastArrayPosition = 6
	 * lastIndex = 1
	 * 
	 * Retrieving element with id=CUT_OFF+3
	 * if(index > lastIndex) { index -= CUT_OFF; } => so index = 3
	 * int shift = (int) (lastIndex - index); => so shift = -2 => out of window
	 * int position = lastArrayPosition - shift; => so position = 3
	 * 
	 * => works !
	 * 
	 * 
	 * 
	 * STATE (t=0)
	 * array is like {0, 0, 0, element3(id=1200), element4(id=1201), element5(id=1202), element6(id=1203),  0}
	 * lastArrayPosition = 6
	 * lastIndex = 1203
	 * 
	 * Retrieving element with id=1201
	 * if(index > lastIndex) { index -= CUT_OFF; } => so index = 1201
	 * int shift = (int) ((lastIndex - index) % length); => so shift = 2
	 * int position = lastArrayPosition - shift; => so position = 4
	 * 
	 * => works !
	 */
	public E get(long index) {
		if(index > lastIndex) { index -= CUT_OFF; }
		int shift = (int) (lastIndex - index);
		if(shift >= length || shift < 0) { throw new IllegalArgumentException("index is out of the time range"); }
		
		int position = lastArrayPosition - shift;
		if(position < 0) { position += length; }
		
		return elements[position];
	}
	
	
}
