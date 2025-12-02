package Agents;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Random;
import jade.core.Agent;
import jade.core.behaviours.OneShotBehaviour;
import jade.core.behaviours.TickerBehaviour;
import jade.domain.DFService;
import jade.domain.FIPAException;
import jade.domain.FIPAAgentManagement.DFAgentDescription;
import jade.domain.FIPAAgentManagement.ServiceDescription;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;

public class Workshop extends Agent {
    
    private int skills; // Number of skills available for product generation.
    private int lambda1; // Minimum time interval for product generation.
    private int lambda2; // Maximum time interval for product generation.
    private Random random = new Random();

    @Override
    protected void setup() {
        System.out.println(getLocalName() + " started.");

        // Get the arguments.
        Object[] args = getArguments();
        if (args != null && args.length >= 3) {
            skills = (int) args[0];
            lambda1 = (int) args[1];
            lambda2 = (int) args[2];
        }

        // Register the Workshop agent
        DFAgentDescription dfd = new DFAgentDescription();
        ServiceDescription sd = new ServiceDescription();
        sd.setName("Workshop");
        sd.setType("Coordination");
        dfd.addServices(sd);
        dfd.setName(getAID());
        try {
            DFService.register(this, dfd);
        } catch (FIPAException fe) {
            fe.printStackTrace();
        }
        addBehaviour(new GenerateProductsBehaviour(random.nextInt(lambda2 - lambda1 + 1) + lambda1*1000));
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
     * GenerateProductsBehaviour is a TickerBehaviour that periodically generates products
     * with a random set of required skills.
     * 
     * This behaviour is responsible for creating a product with a random number of skills
     * from a predefined list of skills. Each skill can only be used once per product generation.
     * After generating the product, it assigns the product to another behaviour for further processing.
     * 
     * {@code GenerateProductsBehaviour(int period)}: Initializes the behaviour with a specified period and populates the skill list.
     * {@code onTick()}: Called periodically to generate a product with a random set of skills and assign it to another behaviour.
     * {@code skillList}: A list of available skills for product generation.
     */
    private class GenerateProductsBehaviour extends TickerBehaviour {
        
        private ArrayList<String> skillList = new ArrayList<>();
        
        public GenerateProductsBehaviour(int period) {
            super(Workshop.this, period);
            for (int i = 1; i <= skills; i++) {
                skillList.add(String.valueOf(i));
            } 
        }

        @Override
        public void onTick() {
            HashMap<String, Boolean> product = new HashMap<>();
            int n = random.nextInt(skills) + 1; // Number of skills required for the product.
            ArrayList<String> usedSkillsList = new ArrayList<>();
            while (product.size() < n) { // Randomly select n skills from the list of skills and add them to the product. skill can only be used once.
                String skill = skillList.get(random.nextInt(skillList.size()));
                product.put(skill, false);
                usedSkillsList.add(skill);
                skillList.remove(skill);
            }
            skillList.addAll(usedSkillsList);
            System.out.println("Workshop generated a product.");
            addBehaviour(new AssignProductBehaviour(product));
        }
    }

    /**
     * AssignProductBehaviour is a OneShotBehaviour that handles the assignment of a product to a manager.
     * It listens for a REQUEST message and responds with a CONFIRM message containing the product details.
     */
    private class AssignProductBehaviour extends OneShotBehaviour {

        private HashMap<String, Boolean> product;

        public AssignProductBehaviour(HashMap<String, Boolean> product) {
            super(Workshop.this);
            this.product = product;
        }

        /**
         * This method is an overridden action method that handles incoming ACL messages.
         * It listens for messages with the performative type REQUEST.
         * When a message is received, it creates a reply message with the performative type CONFIRM.
         * The reply message contains the product object as its content.
         * The reply is then sent back to the sender of the original message.
         * If an IOException occurs while setting the content of the reply message, the stack trace is printed.
         * Additionally, a message is printed to the console indicating that the product has been assigned to the sender.
         */
        @Override
        public void action() {
            MessageTemplate mt = MessageTemplate.MatchPerformative(ACLMessage.REQUEST);
            ACLMessage msg = receive(mt);
            if (msg != null) {
                ACLMessage reply = msg.createReply();
                reply.setPerformative(ACLMessage.CONFIRM);
                try {
                    reply.setContentObject(product);
                } catch (IOException e) {
                    e.printStackTrace();
                }
                send(reply);
                System.out.println("Workshop -> " + msg.getSender().getLocalName() + " : Product assigned.");
            }
        }
    }
    
}