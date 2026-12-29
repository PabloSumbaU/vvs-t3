describe('E2E-01: buscar, reservar, pagar y cancelar', () => {
    it('completa el flujo de una habitacion doble', () => {
        const fecha = (dias) => new Date(Date.now() + dias * 86400000).toISOString().slice(0, 10);
        const inicio = 30 + Math.floor(Math.random() * 300);

        cy.visit('/');
        cy.contains('label', 'Llegada').find('input').type(fecha(inicio));
        cy.contains('label', 'Salida').find('input').type(fecha(inicio + 3));
        cy.contains('button', 'Buscar habitaciones').click();
        cy.get('[role="status"]').should('contain', 'habitaciones disponibles');

        cy.contains('label', 'Habitación').find('select').select('102');
        cy.contains('label', 'Nombre').find('input').type('Ana Vera');
        cy.contains('label', 'Correo').find('input').type('ana@correo.ec');
        cy.contains('button', 'Reservar').click();
        cy.get('[role="status"]').should('contain', 'CONFIRMADA');

        cy.contains('button', 'Pagar').click();
        cy.get('[role="status"]').should('contain', 'PAGADA. Total 345.00 USD');

        cy.contains('button', 'Cancelar').click();
        cy.get('[role="status"]').should('contain', 'CANCELADA');
    });
});