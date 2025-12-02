package Agents;

import java.io.IOException;
import java.util.HashMap;
import jade.core.AID;
import jade.core.Agent;
import jade.core.behaviours.CyclicBehaviour;
import jade.core.behaviours.OneShotBehaviour;
import jade.core.behaviours.TickerBehaviour;
import jade.domain.DFService;
import jade.domain.FIPAException;
import jade.domain.FIPAAgentManagement.DFAgentDescription;
import jade.domain.FIPAAgentManagement.ServiceDescription;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import jade.lang.acl.UnreadableException;

public class Manager extends Agent {
    
    private int i;
    private DFAgentDescription workshopOrManager = null;

    @Override
    protected void setup() {
        System.out.println(getLocalName() + " started.");

        // Get the arguments
        Object[] args = getArguments();
        if (args != null && args.length >= 1) {
            i = (int) args[0];
        }

        // Register the Manager agent
        DFAgentDescription dfd = new DFAgentDescription();
        ServiceDescription sd = new ServiceDescription();
        sd.setName("Manager");
        sd.setType(String.valueOf(i));
        dfd.addServices(sd);
        dfd.setName(getAID());
        try {
            DFService.register(this, dfd);
        } catch (FIPAException fe) {
            fe.printStackTrace();
        }
        addBehaviour(new FindWorkshopBehaviour());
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

    private DFAgentDescription getRobotsTemplate() {
        DFAgentDescription template = new DFAgentDescription();
        ServiceDescription sd = new ServiceDescription();
        sd.setName("Robot");
        sd.setType(String.valueOf(i));
        template.addServices(sd);
        return template;
    }

    /**
     * This class defines a behavior for the Manager agent to find a workshop or another manager.
     * It extends the TickerBehaviour class and periodically searches for a service in the directory facilitator (DF).
     * If a matching service is found, it assigns it to the workshopOrManager variable and adds a new behavior to request products.
     * The search is performed every 1000 milliseconds.
     */
    private class FindWorkshopBehaviour extends TickerBehaviour {

        public FindWorkshopBehaviour() {
            super(Manager.this, 1000);
        }

        @Override
        public void onTick() {
            DFAgentDescription template = new DFAgentDescription();
            ServiceDescription sd = new ServiceDescription();
            sd.setName("Manager");
            sd.setType(String.valueOf(i-1));
            template.addServices(sd);
            try {
                DFAgentDescription[] result = DFService.search(myAgent, template);
                if (result.length > 0) {
                    workshopOrManager = result[0];
                } else {
                    sd.setName("Workshop");
                    sd.setType("Coordination");
                    workshopOrManager = DFService.search(myAgent, template)[0];
                }
            } catch (FIPAException fe) {
                fe.printStackTrace();
            }
            if (workshopOrManager != null) {
                addBehaviour(new RequestProductsBehaviour());
                stop();
            }
        }

    }

    /**
     * This class defines a behavior for requesting products from a workshop or manager.
     * It extends the OneShotBehaviour class, meaning it will be executed only once.
     * 
     * The behavior sends a request message to the workshop or manager, asking for products.
     * It waits for a confirmation message in response, which contains a HashMap of products.
     * If a valid response is received, it adds a new behavior to assign the products.
     * 
     * Constructor:
     * - RequestProductsBehaviour(): Initializes the behavior with a reference to the outer Manager class.
     * 
     * Methods:
     * - action(): The main method that defines the behavior's actions. It sends a request message,
     *   waits for a confirmation message, and processes the received product information.
     * 
     * Annotations:
     * - @SuppressWarnings("unchecked"): Suppresses warnings related to unchecked type casting.
     * 
     */
    private class RequestProductsBehaviour extends OneShotBehaviour {

        public RequestProductsBehaviour() {
            super(Manager.this);
        }

        @SuppressWarnings("unchecked")
        @Override
        public void action() {
            ACLMessage request = new ACLMessage(ACLMessage.REQUEST);
            request.addReceiver(workshopOrManager.getName());
            request.setContent("Requesting product");
            send(request);
            MessageTemplate mt = MessageTemplate.MatchPerformative(ACLMessage.CONFIRM);
            ACLMessage msg = blockingReceive(mt);
            if (msg != null) {
                try {
                    HashMap<String, Boolean> product = (HashMap<String, Boolean>) msg.getContentObject();
                    addBehaviour(new AssignProductsBehaviour(product));
                } catch (UnreadableException e) {
                    e.printStackTrace();
                }
            }
        }

    }

    /**
     * This class represents a cyclic behavior for assigning products to robots.
     * It searches for available robots, evaluates their skills, and assigns products
     * to the "best-suited" robot based on the required skills.
     */
    private class AssignProductsBehaviour extends CyclicBehaviour {

        private HashMap<String, Boolean> product;

        public AssignProductsBehaviour(HashMap<String, Boolean> product) {
            super(Manager.this);
            this.product = product;
        }

        @SuppressWarnings("unchecked")
        @Override
        public void action() {
            DFAgentDescription template = getRobotsTemplate();
            int score = 0;
            AID bestRobot = null;
            try {
                DFAgentDescription[] result = DFService.search(myAgent, template);
                if (result.length > 0) {
                    for (DFAgentDescription robot : result) { // Evaluate the skills of each robot and assign the product to the "best-suited" robot.
                        int scoreRobot = 0;
                        ACLMessage request = new ACLMessage(ACLMessage.REQUEST);
                        request.addReceiver(robot.getName());
                        request.setContent("Requesting skills");
                        send(request);
                        MessageTemplate mt = MessageTemplate.MatchPerformative(ACLMessage.INFORM);
                        ACLMessage msg = blockingReceive(mt, 100);
                        if (msg != null) {
                            try {
                                HashMap<String, Double> robotSkills = (HashMap<String, Double>) msg.getContentObject(); 
                                for (String skill : product.keySet()) { // Compare the product skills with the robot skills.
                                    if (robotSkills.containsKey(skill) && product.get(skill) == false) {
                                        scoreRobot += 1;
                                    }
                                }
                                if (scoreRobot > score) { // Assign the product to the robot with the highest score.
                                    score = scoreRobot;
                                    bestRobot = robot.getName();
                                }
                            } catch (UnreadableException e) {
                                e.printStackTrace();
                            }
                        }
                    }
                }
            } catch (FIPAException fe) {
                fe.printStackTrace();
            }
            if (bestRobot != null) {
                ACLMessage delivery = new ACLMessage(ACLMessage.CONFIRM);
                delivery.addReceiver(bestRobot);
                try {
                    delivery.setContentObject(product);
                } catch (IOException e) {
                    e.printStackTrace();
                }
                send(delivery);
                System.out.println(getLocalName() + " -> " + bestRobot.getLocalName() + " : Product assigned.");
            } else { // If no robot is available, try to send the product to the next manager in the chain.
                template = new DFAgentDescription();
                ServiceDescription sd = new ServiceDescription();
                sd.setName("Manager");
                sd.setType(String.valueOf(i+1));
                template.addServices(sd);
                try {
                    DFAgentDescription[] result = DFService.search(myAgent, template);
                    if (result.length > 0) {
                        MessageTemplate mt = MessageTemplate.MatchPerformative(ACLMessage.REQUEST);
                        ACLMessage msg = receive(mt);
                        if (msg != null) {
                            ACLMessage delivery = new ACLMessage(ACLMessage.CONFIRM);
                            delivery.addReceiver(result[0].getName());
                            delivery.setContentObject(product);
                            send(delivery);
                            System.out.println(getLocalName() + " -> " + result[0].getName().getLocalName() + " : Product assigned.");
                        } else {
                            return; // If no manager is available, go to the next cycle.
                        }
                    }
                } catch (FIPAException | IOException fe) {
                    fe.printStackTrace();
                }
            }
            addBehaviour(new RetrieveProductsBehaviour());
            removeBehaviour(this);
        }

    }

    /**
     * RetrieveProductsBehaviour is a OneShotBehaviour that searches for available robots
     * using the Directory Facilitator (DF) service and sends a request to each robot
     * to retrieve a product. If a robot confirms the request and sends a product,
     * the behaviour assigns the product to another behaviour for further processing.
     * If no robots are found or no product is received, it triggers a RequestProductsBehaviour.
     * 
     * Steps performed by this behaviour:
     *   Search for robots using a template.
     *   Send a request to each found robot to retrieve a product.
     *   Wait for a confirmation message from the robot.
     *   If a product is received, assign it to AssignProductsBehaviour.
     *   If no product is received, trigger RequestProductsBehaviour.
     */
    private class RetrieveProductsBehaviour extends OneShotBehaviour {

        @SuppressWarnings("unchecked")
        @Override
        public void action() {
            DFAgentDescription template = getRobotsTemplate();
            try {
                DFAgentDescription[] result = DFService.search(myAgent, template);
                if (result.length > 0) {
                    for (DFAgentDescription robot : result) {
                        ACLMessage request = new ACLMessage(ACLMessage.REQUEST);
                        request.addReceiver(robot.getName());
                        request.setContent("Requesting product");
                        send(request);
                        MessageTemplate mt = MessageTemplate.MatchPerformative(ACLMessage.CONFIRM);
                        ACLMessage msg = blockingReceive(mt, 100);
                        if (msg != null) {
                            System.out.println(msg.getSender().getLocalName() + " send a product.");
                            try {
                                HashMap<String, Boolean> product = (HashMap<String, Boolean>) msg.getContentObject();
                                addBehaviour(new AssignProductsBehaviour(product));
                                return;
                            } catch (UnreadableException e) {
                                e.printStackTrace();
                            }
                        }
                    }
                }
            } catch (FIPAException fe) {
                fe.printStackTrace();
            }
            addBehaviour(new RequestProductsBehaviour());
        }

    }

}