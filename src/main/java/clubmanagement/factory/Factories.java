package clubmanagement.factory;

import clubmanagement.model.service.ServiceFactory;
import clubmanagement.model.service.impl.ServiceFactoryImpl;
import clubmanagement.db.tdg.GatewayFactory;
import clubmanagement.db.tdg.impl.GatewayFactoryImpl;

public class Factories {
    public static final GatewayFactory persistence = GatewayFactoryImpl.getInstance();
    public static final ServiceFactory service = ServiceFactoryImpl.getInstance();


    private Factories(){}
}
