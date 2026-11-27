package network;

import java.io.Serializable;

public class Request implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final String LOGIN = "LOGIN";
    public static final String GET_SALLES = "GET_SALLES";
    public static final String ADD_SALLE = "ADD_SALLE";
    public static final String UPDATE_SALLE = "UPDATE_SALLE";
    public static final String DELETE_SALLE = "DELETE_SALLE";
    public static final String ADD_RESERVATION = "ADD_RESERVATION";
    public static final String UPDATE_RESERVATION = "UPDATE_RESERVATION";
    public static final String CANCEL_RESERVATION = "CANCEL_RESERVATION";
    public static final String DELETE_RESERVATION = "DELETE_RESERVATION";
    public static final String GET_RESERVATIONS = "GET_RESERVATIONS";

    private String action;
    private Object data;

    public Request() {
    }

    public Request(String action, Object data) {
        this.action = action;
        this.data = data;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public Object getData() {
        return data;
    }

    public void setData(Object data) {
        this.data = data;
    }
}
