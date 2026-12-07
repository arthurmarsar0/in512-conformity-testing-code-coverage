package FSMIO;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;

import java.util.ArrayList;
import java.util.Set;
import java.util.LinkedHashSet;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;

import java.util.Random;

/**
 * A java implementation of FSMIO
 * @author ioannis.parissis@grenoble-inp.fr, jeremie.battiston@grenoble-inp.org, alexis.charpentier@grenoble-inp.org
 *
 * @param <T1> type of the inputs
 * @param <T2> type of the outputs
 */
public class FSMIO<T1, T2> implements java.io.Serializable{
	/**
	 * Serialization default UID
	 */
	private static final long serialVersionUID = 1L;
	
	/* The FSMIO states */
	private List<State> states;
	
	/* The FSMIO states to cover*/
	private List<State> statesToCover;
	
	/* The already covered FSMIO states */
	private List<State> coveredStates;
	
	/* The FSMIO transition function */
	private TransitionFunction<T1, T2> tf;
	
	/* The FSMIO currentState, set to initialState at the beginning and after a reset */
	private State currentState;	
	
	/* The FSMIO initialState */
	private State initialState;
		
	/** 
	 * Builds a FSMIO from a list of states and an initial state (supposed in that list)
	 * @param states list of all the FSMIO states
	 * @param init initial state
	 * 
	 */
	public FSMIO(List<State> states, State init) {
		this.states = states;
		this.statesToCover = new ArrayList<State>(states);
		this.coveredStates = new ArrayList<State>();
		this.tf = new TransitionFunction<T1, T2>();
		this.currentState = this.initialState = init;
	}
	
	/** 
	 * Builds a FSMIO with a initial single state
	 * @param init initial state
	 * 
	 */
	public FSMIO(State init){
		this.currentState = this.initialState = init;
		this.states = new ArrayList<State>();
		this.states.add(init);
		this.statesToCover = new ArrayList<State>(this.states);
		this.coveredStates = new ArrayList<State>();
		this.tf = new TransitionFunction<T1, T2>();
	}
	
	/** 
	 * Builds a FSMIO from a serialized file
	 * @param filname Filename where the object has been serialized
	 * 
	 */
	public FSMIO(String filename) {
		ObjectInputStream ois = null;
		FSMIO<T1, T2> tmp = null;
	    
	    try {
	        final FileInputStream file = new FileInputStream(filename);
	        ois = new ObjectInputStream(file);
	        tmp = (FSMIO<T1, T2>) ois.readObject();
	      } catch (final java.io.IOException e) {
	        e.printStackTrace();
	      } catch (final ClassNotFoundException e) {
	        e.printStackTrace();
	      } finally {
	        try {
	          if (ois != null) {
	            ois.close();
	          }
	        } catch (final IOException ex) {
	          ex.printStackTrace();
	        }
	      }
	    if (tmp != null) {
	    	this.states = tmp.states;
	    	this.statesToCover = tmp.statesToCover;
	    	this.coveredStates = tmp.coveredStates;
	    	this.tf = tmp.tf;
	    	this.currentState = tmp.currentState;
	    	this.initialState = tmp.initialState;
	    }
	}
	
	
	/** 
	 * Saves the current object (serialization)
	 * @param The file name where the object is saved (serialized)
	 * 
	 */
	public void saveObject(String filename) {
		ObjectOutputStream oos = null;

	    try {
	      final FileOutputStream file = new FileOutputStream(filename);
	      oos = new ObjectOutputStream(file);
	      oos.writeObject(this);
	      oos.flush();
	    } catch (final java.io.IOException e) {
	      e.printStackTrace();
	    } finally {
	      try {
	        if (oos != null) {
	          oos.flush();
	          oos.close();
	        }
	      } catch (final IOException ex) {
	        ex.printStackTrace();
	      }
	    }
	  }
	
	/** 
	 * Checks if a state is already in the FSMIO
	 * @param s
	 * @return true if a state equal to s is in the FSMIO
	 * 
	 */
	private boolean containsState(State s){
		boolean contains = false;
		for(State cs : this.states) 
			contains = contains || cs.equals(s);
		return contains;
	}
		

	/** 
	 * Adds a new state in the FSMIO
	 * @param s
	 * @return true if s has been added, false if s was already there
	 * 
	 */
	public boolean addState(State s){		
		boolean done = false;
		if(!containsState(s) && s != null){
			this.states.add(s);
			this.statesToCover.add(s);
			if(initialState==null) {
				initialState=s;
			}
			done = true;
		}
		System.out.println("States after add :" + this.states);
		return done;
	}
	
	/**
	 *  Adds a new transition. 
	 *  States must be in the FSMIO. 
	 *  No other transition from the same state and with the same input must be in the FSMIO 
	 *  @param orig starting state
	 *  @param input 
	 *  @param output
	 *  @param dest target state
	 *  @return true if the transition has been added
	 * 
	 */
	public boolean addTransition(State orig, T1 input, T2 output, State dest){
		boolean done = containsState(orig) && containsState(dest) && getTransition(orig, input) == null;
		if(done){
			this.tf.addTransition(orig, input, output, dest);
		}
		return done;
	}
		
	/**
	 * Resets the FSMIO to initial state
	 * 
	 */
	public void reset(){
			this.currentState = this.initialState;
		}
	
	/**
	 * Resets the FSMIO state and transition coverage
	 * 
	 */
	
	public void resetCoverage() {
		this.coveredStates.clear();
		this.statesToCover.clear();
		this.statesToCover.addAll(states);
		this.gettf().getTransitionsToCover().clear();
		this.gettf().getTransitionsToCover().addAll(this.gettf().getTransitions());
		this.gettf().getCoveredTransitions().clear();
	}
		
	/**
	 *  Fires a transition from current state corresponding to an input.
	 *  Updates the current state.
	 * @param input
	 * @return the corresponding output or null if there is no such transition
	 */
	public T2 doTransition(T1 input){
		T2 res = null;
		Transition<T1, T2> nt = getTransition(currentState, input); 
		if(nt != null){
			this.currentState = nt.getDest();
			State s= this.removeStateToCover(currentState);
			if (s != null) {
				this.coveredStates.add(s);
			}
			this.coverTransition(nt);

			res = nt.getTag().getOutput();
		}
		return res;
	}
	
	
	/**
	 *  Fires a transition sequence from current state corresponding to an input sequence.
	 *  Updates the current state.
	 *  @param inputSequence the input sequence
	 *  @return the produced output sequence

	 */
	public List<T2> doTransitionSequence(List<T1> inputSequence){
		List<T2> outputSequence = new ArrayList<T2>();
		for (T1 input : inputSequence){
			T2 output = doTransition(input);
			outputSequence.add(output);
		}
		return outputSequence;
	}
	
	
	/**
	 * Returns the current state
	 * 
	 */
	public State getCurrentState(){
		return this.currentState;
	}
	
	/**
	 * Returns the initial state
	 * 
	 */
	public State getInitialState(){
		return this.initialState;
	}
	
	
	/**
	 * Returns the transition list of the FSMIO
	 * 
	 */
	public List <Transition<T1, T2>> getTransitions(){
		return this.tf.getTransitions(this.currentState);
	}
	
	public List <Transition<T1, T2>> getTransitionsToCover(){
		return this.tf.getTransitionsToCover();
	}
	
	public List <Transition<T1, T2>> getCoveredTransitions(){
		return this.tf.getCoveredTransitions();
	}
	
	public List<State> getCoveredStates() {
		return coveredStates;
	}

	public List<State> getStatesToCover() {
		return statesToCover;
	}

	/**
	 * Returns the transition function
	 * 
	 */
	public TransitionFunction<T1, T2> gettf(){
		return this.tf;
	}
	
	/**
	 * toString
	 * 
	 */
	public String toString(){
		return "States : "+  this.states + "\n" + this.tf.toString();
	}
	
	/**
	 * Gets a transition from a state corresponding to an input
	 * @param orig the starting state
	 * @param input the transition input
	 * @return the associated transition, null if not found. 
	 * 
	 */
	private Transition<T1, T2> getTransition(State orig, T1 input){
		return this.tf.getTransition(orig,  input);
	}
	

	
	public void removeState(State s)
	{
		//Remove all occurrences of s
		states.remove(s);
		for(Iterator<State> it = states.iterator(); it.hasNext();)
		{
			State state = it.next();
			if(state.equals(s)) {
				it.remove();
				this.removeStateToCover(state);
			}
		}
		for(Iterator<Transition<T1,T2>> it = tf.getTransitions().iterator(); it.hasNext();)
		{
			Transition<T1,T2> t = it.next();
			if(t.getOrig().getName().equals(s.getName()) || t.getDest().getName().equals(s.getName())) {
				it.remove();
				tf.removeTransitionToCover(t);
				tf.removeCoveredTransition(t);
			}
		}
		if(s.getName().equals(initialState.getName()) && states.size() != 0)
			initialState = states.get(0);
		else if(s.getName().equals(initialState.getName()))
			initialState = null;
		reset();
	}

	/**
	 * Removes a state from the states to cover list
	 * Returns null if the state was not in the list
	 * @param state to remove
	 * @return null if not found, the removed state otherwise 
	 * 
	 */
	public State removeStateToCover(State s) {
		Iterator<State> it = this.statesToCover.iterator();
		State state=null;
		boolean found = false;
		while(it.hasNext()) {
			state=it.next();
			if (state.equals(s)) {
				it.remove();
				found = true;
			}
		}
		return found?s:null;
	}
	
	public void removeTransition(int index)
	{
		tf.removeTransition(index);
	}
	
	private void coverTransition(Transition<T1, T2> transition) {
		tf.coverTransition(transition);
	}
	
	/** 
	 * Checks if inputSequence is a synchronizing sequence for this.
	 * Current state is unchanged.
	 * @param inputSequence the candidate synchronizing sequence
	 * @return true iff inputSequence is synchronizing
	 */
	public boolean isSynchronizing(List<T1> inputSequence) {
	    State finalState = null;

	    for (State startState : this.states) {
	        State state = startState;

	        for (T1 input : inputSequence) {
	            Transition<T1, T2> transition =
	                getTransition(state, input);

	            if (transition == null) {
	                return false;
	            }

	            state = transition.getDest();
	        }

	        if (finalState == null) {
	            finalState = state;
	        } else if (!finalState.equals(state)) {
	            return false;
	        }
	    }

	    return true;
	}
	
	
	/**
	 *  Checks if inputSequence is a distinguishing sequence for this
	 * @param inputSequence the candidate distinguishing sequence
	 * @return true iff inputSequence is distinguishing
	 */
	
	
	public boolean isDistinguishing(List<T1> inputSequence){
		boolean dis = true;
		Set<List<T2>> outputSequences = new HashSet<>();
		
		for (State startState : this.states) {
			State state = startState;
			List<T2> output = new ArrayList<>();
			
			
			for (T1 input : inputSequence) {
	            Transition<T1, T2> transition =
	                getTransition(state, input);

	            if (transition == null) {
	                return false;
	            }
	            output.add(transition.getTag().getOutput());
	            state = transition.getDest();
	        }
			
			if (!outputSequences.add(output)) {
	            return false;
	        }
		}
		
		return dis;
	}
	
	
		 
	/**
	 * Executes inputSequence and then distSequence on both iut and this;
	 * @param iut
	 * @param inputSequence
	 * @param distSequence
	 * @return true iff  on both iut and this, executing inputSequence results in the same output sequence AND executing distSequence (assumed to be a distinguishing sequence) results in the same reached state
	 */
	
	public boolean testFSMOneSequence(FSMIO<T1, T2> iut, List<T1> inputSequence, List<T1> distSequence){
		boolean res = true;
		this.reset();
	    iut.reset();

	    List<T2> expectedOutputs =
	        this.doTransitionSequence(inputSequence);

	    List<T2> actualOutputs =
	        iut.doTransitionSequence(inputSequence);

	    if (!expectedOutputs.equals(actualOutputs)) {
	        return false;
	    }

	    List<T2> expectedDistOutputs =
	        this.doTransitionSequence(distSequence);

	    List<T2> actualDistOutputs =
	        iut.doTransitionSequence(distSequence);

	    res = expectedDistOutputs.equals(actualDistOutputs);
		return res;
	}
	
	
	public ArrayList<T1> createHoming (FSMIO<T1,T2> fsm, ArrayList<T1> alphabet){
		ArrayList<T1> res = null;
		// TO COMPLETE (BONUS QUESTION)
		return res;
	}

	
}//endClass
