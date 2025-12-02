package Agents;

import java.io.IOException;
import java.util.HashMap;
import jade.core.Agent;
import jade.core.behaviours.CyclicBehaviour;
import jade.core.behaviours.ParallelBehaviour;
import jade.core.behaviours.TickerBehaviour;
import jade.domain.DFService;
import jade.domain.FIPAException;
import jade.domain.FIPAAgentManagement.DFAgentDescription;
import jade.domain.FIPAAgentManagement.ServiceDescription;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import jade.lang.acl.UnreadableException;

public class Robot extends Agent {
    
    private int i;
    private int skills;
    private int skillsMastered;
    private int lambda3;
    private HashMap<String, Double> robotSkills = new HashMap<String, Double>();

    @Override
    protected void setup() {
        System.out.println(getLocalName() + " started.");

        // Get the arguments
        Object[] args = getArguments();
        if (args != null && args.length >= 4) {
            i = (int) args[0];
            skills = (int) args[1];
            skillsMastered = (int) args[2];
            lambda3 = (int) args[3];
        }

        // Generate the robot skills
        for (int j = 0; j < skillsMastered; j++) {
            int skill = ((skillsMastered * (i - 1) + j) % skills) + 1;
            robotSkills.put(String.valueOf(skill), Math.round((0.01 + (Math.random() * (1.00 - 0.01))) * 100.0) / 100.0);
        }

        // Register the Robot agent
        DFAgentDescription dfd = new DFAgentDescription();
        ServiceDescription sd = new ServiceDescription();
        sd.setName("Robot");
        sd.setType(String.valueOf( (int) Math.ceil(i/5d)));
        dfd.addServices(sd);
        dfd.setName(getAID());
        try {
            DFService.register(this, dfd);
        } catch (FIPAException fe) {
            fe.printStackTrace();
        }
        addBehaviour(new WaitForProductBehaviour());
    }
    
    @Override
    protected void takeDown() {
        try {
            DFService.deregister(this);
        } catch (FIPAException fe) {
            fe.printStackTrace();
        }
        System.out.println(getLocalName() + " stopped.");
    }
    
    /**
     * This class represents a behavior where the robot waits for a product request.
     * It extends CyclicBehaviour, meaning it will repeatedly execute its action method.
     * 
     * The behavior listens for two types of messages:
     * 1. A REQUEST message containing the word "skills". Upon receiving this message,
     *    the robot replies with its skills.
     * 2. A CONFIRM message containing a product. Upon receiving this message,
     *    the robot adds a new behavior to handle the product and removes this behavior.
     * 
     * Methods:
     * - WaitForProductBehaviour(): Constructor that initializes the behavior.
     * - action(): The main method that defines the behavior's actions.
     * 
     * The action method performs the following steps:
     * 1. Waits for a REQUEST message and replies with the robot's skills.
     * 2. Waits for a CONFIRM message and adds a new behavior to handle the product.
     */
    private class WaitForProductBehaviour extends CyclicBehaviour {


        public WaitForProductBehaviour() {
            super(Robot.this);
        }

        @SuppressWarnings("unchecked")
        @Override
        public void action() {
            MessageTemplate mt = MessageTemplate.MatchPerformative(ACLMessage.REQUEST);
            ACLMessage msg = receive(mt);
            if (msg != null && msg.getContent().contains("skills")) {
                ACLMessage reply = msg.createReply();
                reply.setPerformative(ACLMessage.INFORM);
                try {
                    reply.setContentObject(robotSkills);
                } catch (IOException e) {
                    e.printStackTrace();
                }
                send(reply);
            }
            block();
            mt = MessageTemplate.MatchPerformative(ACLMessage.CONFIRM);
            msg = receive(mt);
            if (msg != null) {
                try {
                    HashMap<String, Boolean> product = (HashMap<String, Boolean>) msg.getContentObject();
                    addBehaviour(new MultipleBehaviour(product));
                    removeBehaviour(this);
                } catch (UnreadableException e) {
                    e.printStackTrace();
                }
            }
        }

    }

    /**
     * MultipleBehaviour is a private inner class that extends ParallelBehaviour.
     * It is designed to handle multiple sub-behaviours concurrently.
     * 
     * This behaviour will execute its sub-behaviours until any one of them completes.
     * It adds two sub-behaviours:
     *   OcuppiedBehaviour: A behaviour that handles the occupied state of the robot.
     *   HandleProductBehaviour: A behaviour that processes the given product.
     * 
     * @param product A HashMap containing product information where the key is a String
     *                representing the product attribute and the value is a Boolean indicating
     *                the state of the attribute.
     */
    private class MultipleBehaviour extends ParallelBehaviour {

        public MultipleBehaviour(HashMap<String, Boolean> product) {
            super(Robot.this, WHEN_ANY);
            addSubBehaviour(new OcuppiedBehaviour());
            addSubBehaviour(new HandleProductBehaviour(product));
        }

    }

    private class OcuppiedBehaviour extends CyclicBehaviour {

        @Override
        public void action() {
            receive();
            block();
        }

    }

    /**
     * HandleProductBehaviour is a TickerBehaviour that handles the processing of a product
     * by a robot. It periodically checks and updates the status of the product's required skills.
     * 
     * This behaviour attempts to complete the product by performing the necessary skills
     * that the robot is capable of. If a skill is successfully performed, it updates the product's
     * status. If all skills are completed, it signals the completion of the product and waits for
     * a new product to process.
     * 
     * Constructor:
     *   {@code HandleProductBehaviour(HashMap<String, Boolean> product)}: Initializes the behaviour with the given product.
     * 
     * Methods:
     *   {@code onTick()}: Called periodically to check and update the product's status.
     *   {@code getBestSkill()}: Determines the best skill the robot can perform on the product.
     * 
     * Attributes:
     *   {@code product}: A map representing the skills required for the product and their completion status.
     *   {@code bestSkill}: The best skill the robot can perform on the product.
     */
    private class HandleProductBehaviour extends TickerBehaviour {

        private HashMap<String, Boolean> product;
        private String bestSkill;

        public HandleProductBehaviour(HashMap<String, Boolean> product) {
            super(Robot.this, 10);
            this.product = product;
            bestSkill = getBestSkill();
        }

        @Override
        public void onTick() {
            if (product.get(bestSkill) == false) {
                new Thread(() -> { // Create a new thread to simulate the time taken to perform the skill.
                    try {
                        Thread.sleep(lambda3 * 1000);
                    } catch (InterruptedException e) {
                        e.printStackTrace();
                    }
                }).start();
                if (Math.round(Math.random() * 100) / 100d <= Robot.this.robotSkills.get(bestSkill)) { // Check if the skill is successfully performed.
                    product.put(bestSkill, true);
                } else {
                    return; // If the skill is not performed, wait for the next tick. Ensure the best skill will be set to true.
                }
            }
            for (String skill : product.keySet()) {
                if (robotSkills.containsKey(skill) && 0.5 <= robotSkills.get(skill) && product.get(skill) == false) { // Check if the robot can perform the skill if at least 50% chance of success.
                    for (int i = 0; i < 4; i++) {
                        new Thread(() -> {
                            try {
                                Thread.sleep(lambda3 * 1000);
                            } catch (InterruptedException e) {
                                e.printStackTrace();
                            }
                        }).start();
                        if (Math.round(Math.random() * 100) / 100d <= robotSkills.get(skill)) {
                            product.put(skill, true);
                            break;
                        }
                    }
                }
            }
            for (String skill : product.keySet()) { // Check if all skills are completed. If not, continue processing the product and send it back to the manager.
                if (!product.get(skill)) {
                    addBehaviour(new SendProductBehaviour(product));
                    stop();
                    return;
                } 
            }
            System.out.println(getLocalName() + " finished a product.");
            addBehaviour(new WaitForProductBehaviour());
            stop();
        }

        /**
         * Determines the best skill that the robot possesses which is not yet used in the product.
         * The best skill is defined as the skill with the highest proficiency level.
         *
         * @return the name of the best skill that the robot possesses and is not yet used in the product,
         *         or {@code null} if no such skill is found.
         */
        private String getBestSkill() {
            double pSkill = -1; 
            String bestSkill = null;
            for (String skill : product.keySet()) {
                if (robotSkills.containsKey(skill) && product.get(skill) == false) {
                    if (robotSkills.get(skill) > pSkill) {
                        pSkill = robotSkills.get(skill);
                        bestSkill = skill;
                    }
                }
            }
            return bestSkill;
        }

    }

    /**
     * This class represents a behavior for sending a product in a multi-agent system.
     * It extends the CyclicBehaviour class and is designed to handle incoming messages
     * that request a product. When a message containing the keyword "product" is received,
     * it replies with a confirmation message and includes the product information.
     * 
     * The behavior is initialized with a HashMap representing the product, where the key
     * is a String and the value is a Boolean indicating the product's status.
     * 
     * Upon receiving a valid message, the behavior:
     * 1. Creates a reply message with a CONFIRM performative.
     * 2. Sets the content of the reply message to the product information.
     * 3. Sends the reply message.
     * 4. Prints a confirmation message to the console.
     * 5. Adds a new WaitForProductBehaviour to handle further actions.
     * 6. Removes itself from the agent's behavior list.
     * 
     * If no valid message is received, the behavior blocks and waits for the next message.
     * 
     * @param product A HashMap containing the product information.
     */
    private class SendProductBehaviour extends CyclicBehaviour {

        private HashMap<String, Boolean> product;

        public SendProductBehaviour(HashMap<String, Boolean> product) {
            this.product = product;
        }

        @Override
        public void action() {
            ACLMessage msg = receive();
            if (msg != null && msg.getContent().contains("product")) {
                ACLMessage reply = msg.createReply();
                reply.setPerformative(ACLMessage.CONFIRM);
                try {
                    reply.setContentObject(product);
                } catch (IOException e) {
                    e.printStackTrace();
                }
                send(reply);
                System.out.println(getLocalName() + " -> " + msg.getSender().getLocalName() + " : Product assigned.");
                addBehaviour(new WaitForProductBehaviour());
                removeBehaviour(this);
            } else {
                block();
            }
        }

    }

}