package ips.clubmanagement.factory;

import ips.clubmanagement.model.service.ServiceFactory;
import ips.clubmanagement.model.service.impl.ServiceFactoryImpl;
import ips.clubmanagement.db.tdg.GatewayFactory;
import ips.clubmanagement.db.tdg.impl.GatewayFactoryImpl;

public class Factories {
    public static final GatewayFactory persistence = GatewayFactoryImpl.getInstance();
    public static final ServiceFactory service = ServiceFactoryImpl.getInstance();


    private Factories(){

    }
}
